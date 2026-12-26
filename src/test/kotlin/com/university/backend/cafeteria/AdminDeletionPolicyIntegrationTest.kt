package com.university.backend.cafeteria

import com.university.backend.security.JwtAuthenticatedUser
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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

/**
 * Deleting people must never strand orders:
 * - Customer: ACCEPTED orders block deletion (409); PENDING orders are auto-cancelled with stock restored.
 * - Employee: deleting the LAST active employee is blocked while ACCEPTED orders exist;
 *   with other employees remaining (or only PENDING orders) deletion is allowed.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminDeletionPolicyIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val jdbc: JdbcTemplate
) {
    private val tag = System.nanoTime().toString().takeLast(7)
    private var cafe = 0
    private var item = 0
    private lateinit var admin: JwtAuthenticatedUser
    private lateinit var employee: JwtAuthenticatedUser
    private lateinit var customer: JwtAuthenticatedUser

    @BeforeEach
    fun setUp() {
        cafe = insert("INSERT INTO cafeterias (name, phone, created_at) VALUES ('DelPolicy $tag', '079$tag', now()) RETURNING cafeteria_id")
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
    fun `deleting a customer auto-cancels pending orders, restores stock, then deletes the customer`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(8, stockQty())

        assertEquals(204, deleteCustomer().first)
        assertEquals("CANCELLED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(10, stockQty())
        assertEquals(true, personDeleted(customer.userId))
    }

    @Test
    fun `a customer with accepted orders cannot be deleted until they are completed`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(200, accept(id).first)

        val (code, body) = deleteCustomer()
        assertEquals(409, code, body)
        assertEquals("ACCEPTED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(8, stockQty())
        assertEquals(false, personDeleted(customer.userId))
    }

    @Test
    fun `the last employee cannot be deleted while accepted orders exist`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(200, accept(id).first)

        val (code, body) = deleteEmployee(employee.userId)
        assertEquals(409, code, body)
        assertEquals(false, personDeleted(employee.userId))
        assertEquals("ACCEPTED", text("SELECT status FROM orders WHERE order_id = $id"))
    }

    @Test
    fun `a non-last employee can be deleted while accepted orders exist`() {
        val other = person("EMPLOYEE", cafe, 4)
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")
        assertEquals(200, accept(id).first)

        assertEquals(204, deleteEmployee(employee.userId).first)
        assertEquals(true, personDeleted(employee.userId))
        assertEquals(false, personDeleted(other.userId))
        assertEquals("ACCEPTED", text("SELECT status FROM orders WHERE order_id = $id"))
    }

    @Test
    fun `the last employee can be deleted with only pending orders, and cafeteria delete then recovers them`() {
        assertEquals(201, order().first)
        val id = insert("SELECT order_id FROM orders WHERE cafeteria_id = $cafe")

        assertEquals(204, deleteEmployee(employee.userId).first)
        assertEquals(true, personDeleted(employee.userId))
        assertEquals("PENDING", text("SELECT status FROM orders WHERE order_id = $id"))

        assertEquals(204, send(DELETE, "/api/admin/cafeterias/$cafe", admin).first)
        assertEquals("CANCELLED", text("SELECT status FROM orders WHERE order_id = $id"))
        assertEquals(10, stockQty())
    }

    private fun order() = send(POST, "/api/customer/orders", customer, """{"cafeteriaId":$cafe,"items":[{"itemId":$item,"quantity":2}]}""")
    private fun accept(orderId: Int) = send(PATCH, "/api/employee/orders/$orderId/accept", employee)
    private fun deleteCustomer() = send(DELETE, "/api/admin/customers/${customer.userId}", admin)
    private fun deleteEmployee(employeeId: Long) = send(DELETE, "/api/admin/employees/$employeeId", admin)
    private fun stockQty() = insert("SELECT quantity FROM stock WHERE cafeteria_id = $cafe")
    private fun personDeleted(personId: Long) =
        jdbc.queryForObject("SELECT deleted_at IS NOT NULL FROM people WHERE person_id = $personId", Boolean::class.java)!!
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
        val email = "x$digit$tag@example.com"
        val id = jdbc.queryForObject(
            """INSERT INTO people (full_name, phone, email, hash_password, role_id, cafeteria_id)
               VALUES (?, ?, ?, 'x', (SELECT role_id FROM roles WHERE role_name = ?), ?) RETURNING person_id""",
            Long::class.java, "Test $role", "077$digit${tag.takeLast(6)}", email, role, cafeteria
        )!!
        return JwtAuthenticatedUser(id, email, role, cafeteria)
    }
}
