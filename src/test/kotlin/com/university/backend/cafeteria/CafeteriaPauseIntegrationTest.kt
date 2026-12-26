package com.university.backend.cafeteria

import com.university.backend.security.JwtAuthenticatedUser
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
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
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Pausing a cafeteria stops new orders (409) without touching existing ones; resuming re-enables ordering. */
@SpringBootTest
@AutoConfigureMockMvc
class CafeteriaPauseIntegrationTest @Autowired constructor(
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
        cafe = insert("INSERT INTO cafeterias (name, phone, created_at) VALUES ('Pause $tag', '079$tag', now()) RETURNING cafeteria_id")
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
    fun `pause blocks new orders and resume allows them again`() {
        assertEquals(200, pause().first)
        val pausedAt = paused()
        assertNotNull(pausedAt)

        // Re-pausing is a no-op: the original timestamp is kept.
        assertEquals(200, pause().first)
        assertEquals(pausedAt, paused())

        val (code, body) = order()
        assertEquals(409, code, body)
        assertEquals(0, insert("SELECT count(*) FROM orders WHERE cafeteria_id = $cafe"))

        assertEquals(200, resume().first)
        assertNull(paused())
        assertEquals(201, order().first)
    }

    @Test
    fun `delete while paused auto-cancels pending orders and restores stock`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(200, pause().first)

        assertEquals(204, delete().first)
        assertEquals("CANCELLED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(10, insert("SELECT quantity FROM stock WHERE cafeteria_id = $cafe"))
        assertEquals(true, isDeleted())
    }

    @Test
    fun `accepted orders block delete even while paused`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(200, send(PATCH, "/api/employee/orders/$id/accept", employee).first)
        assertEquals(200, pause().first)

        val (code, body) = delete()
        assertEquals(409, code, body)
        assertEquals("ACCEPTED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(false, isDeleted())
    }

    @Test
    fun `a pause waits for an order being created and then blocks the next one`() {
        lateinit var result: CompletableFuture<Pair<Int, String>>
        transaction.executeWithoutResult {
            jdbc.queryForList("SELECT 1 FROM cafeterias WHERE cafeteria_id = $cafe FOR SHARE") // what createOrder does
            result = CompletableFuture.supplyAsync { pause() }
            Thread.sleep(1000)
            jdbc.update("INSERT INTO orders (customer_id, cafeteria_id, status, total_price, created_at, updated_at) VALUES (${customer.userId}, $cafe, 'PENDING', 2, now(), now())")
        }
        assertEquals(200, result.get(20, TimeUnit.SECONDS).first)
        assertNotNull(paused())
        // The in-flight order still exists as PENDING; the next order is refused.
        assertEquals("PENDING", text("SELECT status FROM orders WHERE cafeteria_id = $cafe"))
        assertEquals(409, order().first)
    }

    private fun order() = send(POST, "/api/customer/orders", customer, """{"cafeteriaId":$cafe,"items":[{"itemId":$item,"quantity":2}]}""")
    private fun pause() = send(POST, "/api/admin/cafeterias/$cafe/pause", admin)
    private fun resume() = send(POST, "/api/admin/cafeterias/$cafe/resume", admin)
    private fun delete() = send(DELETE, "/api/admin/cafeterias/$cafe", admin)
    private fun paused(): LocalDateTime? =
        jdbc.queryForObject("SELECT paused_at FROM cafeterias WHERE cafeteria_id = $cafe", LocalDateTime::class.java)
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
        val email = "p$digit$tag@example.com"
        val id = jdbc.queryForObject(
            """INSERT INTO people (full_name, phone, email, hash_password, role_id, cafeteria_id)
               VALUES (?, ?, ?, 'x', (SELECT role_id FROM roles WHERE role_name = ?), ?) RETURNING person_id""",
            Long::class.java, "Test $role", "077$digit${tag.takeLast(6)}", email, role, cafeteria
        )!!
        return JwtAuthenticatedUser(id, email, role, cafeteria)
    }
}
