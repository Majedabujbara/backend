package com.university.backend.cafeteria

import com.university.backend.security.JwtAuthenticatedUser
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpMethod
import org.springframework.http.HttpMethod.*
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.springframework.transaction.support.TransactionTemplate
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Hybrid policy: ACCEPTED orders block deletion (409); PENDING orders are auto-cancelled with stock restored, then the cafeteria is deleted. */
@SpringBootTest
@AutoConfigureMockMvc
class CafeteriaDeletionIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val jdbc: JdbcTemplate,
    private val transaction: TransactionTemplate
) {
    private val tag = System.nanoTime().toString().takeLast(7)
    private var cafe = 0
    private var item = 0
    private lateinit var admin: JwtAuthenticatedUser
    private lateinit var employee: JwtAuthenticatedUser
    private lateinit var customer: JwtAuthenticatedUser

    @BeforeEach
    fun setUp() {
        cafe = insert("INSERT INTO cafeterias (name, phone, created_at) VALUES ('Del $tag', '079$tag', now()) RETURNING cafeteria_id")
        item = insert("INSERT INTO items (name, price, active) VALUES ('Tea $tag', 2, true) RETURNING item_id")
        jdbc.update("INSERT INTO stock (cafeteria_id, item_id, quantity, active) VALUES ($cafe, $item, 10, true)")
        admin = person("ADMIN", null, 1)
        employee = person("EMPLOYEE", cafe, 2)
        customer = person("CUSTOMER", null, 3)
    }

    @AfterEach
    fun tearDown() {
        jdbc.update("DELETE FROM orders WHERE cafeteria_id = $cafe")
        jdbc.update("DELETE FROM stock WHERE cafeteria_id = $cafe")
        jdbc.update("DELETE FROM items WHERE item_id = $item")
        jdbc.update("DELETE FROM people WHERE email LIKE '%$tag@example.com'")
        jdbc.update("DELETE FROM cafeterias WHERE cafeteria_id = $cafe")
    }

    @Test
    fun `accepted orders block the delete and nothing changes`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        jdbc.update("UPDATE orders SET status = 'ACCEPTED' WHERE order_id = $id")

        val (code, body) = delete()
        assertEquals(409, code)
        assertEquals(true, body.contains("1 accepted"), body)
        assertEquals("ACCEPTED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(8, insert("SELECT quantity FROM stock WHERE cafeteria_id = $cafe"))
        assertEquals(1, insert("SELECT count(*) FROM people WHERE cafeteria_id = $cafe AND deleted_at IS NULL"))
        assertEquals(false, isDeleted())
    }

    @Test
    fun `pending orders are auto-cancelled with stock restored when the cafeteria is deleted`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")

        assertEquals(204, delete().first)
        assertEquals("CANCELLED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(10, insert("SELECT quantity FROM stock WHERE cafeteria_id = $cafe"))
        assertEquals(0, insert("SELECT count(*) FROM people WHERE cafeteria_id = $cafe AND deleted_at IS NULL"))
        assertEquals(true, isDeleted())
    }

    @Test
    fun `the cafeteria can be deleted once every order is finished`() {
        order()
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(200, send(POST, "/api/orders/$id/cancel", customer).first)
        jdbc.update("INSERT INTO orders (customer_id, cafeteria_id, status, total_price, created_at, updated_at) VALUES (${customer.userId}, $cafe, 'COMPLETED', 2, now(), now())")

        assertEquals(204, delete().first)
        assertEquals(true, isDeleted())
        assertEquals(0, insert("SELECT count(*) FROM people WHERE cafeteria_id = $cafe AND deleted_at IS NULL"))
        assertEquals(404, order().first)
        assertEquals(404, delete().first)
    }

    @Test
    fun `an order sent while the cafeteria is being deleted is refused`() {
        lateinit var result: CompletableFuture<Pair<Int, String>>
        transaction.executeWithoutResult {
            jdbc.update("UPDATE cafeterias SET deleted_at = now() WHERE cafeteria_id = $cafe")
            result = CompletableFuture.supplyAsync { order() }
            Thread.sleep(1000)
        }
        assertEquals(404, result.get(20, TimeUnit.SECONDS).first)
        assertEquals(0, insert("SELECT count(*) FROM orders WHERE cafeteria_id = $cafe"))
    }

    @Test
    fun `a delete waits for an order that is being created then auto-cancels it`() {
        lateinit var result: CompletableFuture<Pair<Int, String>>
        transaction.executeWithoutResult {
            jdbc.queryForList("SELECT 1 FROM cafeterias WHERE cafeteria_id = $cafe FOR SHARE") // what createOrder does
            result = CompletableFuture.supplyAsync { delete() }
            Thread.sleep(1000)
            jdbc.update("INSERT INTO orders (customer_id, cafeteria_id, status, total_price, created_at, updated_at) VALUES (${customer.userId}, $cafe, 'PENDING', 2, now(), now())")
        }
        assertEquals(204, result.get(20, TimeUnit.SECONDS).first)
        assertEquals(true, isDeleted())
        assertEquals("CANCELLED", text("SELECT status FROM orders WHERE cafeteria_id = $cafe"))
    }

    private fun order() = send(POST, "/api/customer/orders", customer, """{"cafeteriaId":$cafe,"items":[{"itemId":$item,"quantity":2}]}""")
    private fun delete() = send(DELETE, "/api/admin/cafeterias/$cafe", admin)
    private fun isDeleted() = jdbc.queryForObject("SELECT deleted_at IS NOT NULL FROM cafeterias WHERE cafeteria_id = $cafe", Boolean::class.java)!!
    private fun insert(sql: String) = jdbc.queryForObject(sql, Int::class.java)!!
    private fun text(sql: String) = jdbc.queryForObject(sql, String::class.java)!!

    private fun send(method: HttpMethod, url: String, user: JwtAuthenticatedUser, body: String? = null): Pair<Int, String> {
        val auth = UsernamePasswordAuthenticationToken(user, null, listOf(SimpleGrantedAuthority("ROLE_${user.role}")))
        val call = request(method, url).with(authentication(auth))
        if (body != null) call.contentType(MediaType.APPLICATION_JSON).content(body)
        return mockMvc.perform(call).andReturn().response.let { it.status to it.contentAsString }
    }

    private fun person(role: String, cafeteria: Int?, digit: Int): JwtAuthenticatedUser {
        val email = "d$digit$tag@example.com"
        val id = jdbc.queryForObject(
            """INSERT INTO people (full_name, phone, email, hash_password, role_id, cafeteria_id)
               VALUES (?, ?, ?, 'x', (SELECT role_id FROM roles WHERE role_name = ?), ?) RETURNING person_id""",
            Long::class.java, "Test $role", "077$digit${tag.takeLast(6)}", email, role, cafeteria
        )!!
        return JwtAuthenticatedUser(id, email, role, cafeteria)
    }
}
