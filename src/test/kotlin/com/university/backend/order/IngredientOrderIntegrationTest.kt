package com.university.backend.order

import com.university.backend.security.JwtAuthenticatedUser
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Acceptance test: mixed orders, ingredient removal, races and cancellation, over the real routes. */
@SpringBootTest
@AutoConfigureMockMvc
class IngredientOrderIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val jdbc: JdbcTemplate
) {
    private val tag = System.nanoTime().toString().takeLast(7)
    private var cafeteriaId = 0
    private lateinit var customer: JwtAuthenticatedUser
    private lateinit var employee: JwtAuthenticatedUser

    private var juice = 0     // ready-made, 10 in stock
    private var burger = 0    // beef 200 G (required) + cheese 1 PCS (removable)
    private var sandwich = 0  // beef 0.1 KG (required) + cheese 2 PCS (removable)
    private var beef = 0      // kept in KG, 1 KG available
    private var cheese = 0    // kept in PCS, 10 available

    @BeforeEach
    fun setUp() {
        cafeteriaId = insert("INSERT INTO cafeterias (name, phone, created_at) VALUES (?, ?, now()) RETURNING cafeteria_id",
            "Ingredient Cafe $tag", "079$tag").toInt()
        customer = person("CUSTOMER", null)
        employee = person("EMPLOYEE", cafeteriaId)

        beef = ingredient("Beef $tag", "KG", "1.000")
        cheese = ingredient("Cheese $tag", "PCS", "10.000")
        juice = offeredItem("Juice $tag", "1.50", 10)
        burger = offeredItem("Burger $tag", "3.00", 0)
        sandwich = offeredItem("Sandwich $tag", "2.00", 0)
        recipe(burger, beef, "200", "G", removable = false)
        recipe(burger, cheese, "1", "PCS", removable = true)
        recipe(sandwich, beef, "0.1", "KG", removable = false)
        recipe(sandwich, cheese, "2", "PCS", removable = true)
    }

    @AfterEach
    fun tearDown() {
        val orders = "(SELECT order_id FROM orders WHERE cafeteria_id = $cafeteriaId)"
        jdbc.update("DELETE FROM ingredient_stock_updates WHERE cafeteria_id = $cafeteriaId")
        jdbc.update("DELETE FROM payments WHERE receipt_id IN (SELECT receipt_id FROM receipts WHERE order_id IN $orders)")
        jdbc.update("DELETE FROM receipts WHERE order_id IN $orders")
        jdbc.update("DELETE FROM order_item_removed_ingredients WHERE order_item_id IN (SELECT order_item_id FROM order_items WHERE order_id IN $orders)")
        jdbc.update("DELETE FROM orders WHERE cafeteria_id = $cafeteriaId")
        jdbc.update("DELETE FROM stock WHERE cafeteria_id = $cafeteriaId")
        jdbc.update("DELETE FROM cafeteria_ingredients WHERE cafeteria_id = $cafeteriaId")
        jdbc.update("DELETE FROM item_ingredients WHERE item_id IN ($juice, $burger, $sandwich)")
        jdbc.update("DELETE FROM ingredients WHERE ingredient_id IN ($beef, $cheese)")
        jdbc.update("DELETE FROM items WHERE item_id IN ($juice, $burger, $sandwich)")
        jdbc.update("DELETE FROM people WHERE person_id IN (${customer.userId}, ${employee.userId})")
        jdbc.update("DELETE FROM cafeterias WHERE cafeteria_id = $cafeteriaId")
    }

    @Test
    fun `mixed order combines shared ingredients, converts units and keeps the price`() {
        order(line(juice, 2), line(burger, 2, cheese), line(sandwich, 1))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.totalAmount").value(11.0)) // 2x1.50 + 2x3.00 + 2.00
            .andExpect(jsonPath("$.items[1].removedIngredients[0]").value("Cheese $tag"))
            .andExpect(jsonPath("$.items[2].removedIngredients", hasSize<Any>(0)))

        assertEquals(8, juiceStock())
        assertAmount("0.500", balance(beef))   // 1 KG - (2 x 200 G + 0.1 KG)
        assertAmount("8.000", balance(cheese)) // only the sandwich used cheese
        assertEquals(2, movements("ORDER_DEDUCTION"))
    }

    @Test
    fun `same item with different removals stays on separate lines`() {
        order(line(burger, 1), line(burger, 1, cheese), line(burger, 1))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.items", hasSize<Any>(2)))
            .andExpect(jsonPath("$.items[0].quantity").value(2))
        assertAmount("8.000", balance(cheese))
    }

    @Test
    fun `required, foreign and ready-made removals are rejected with 400 and nothing is deducted`() {
        order(line(juice, 1), line(burger, 1, beef)).andExpect(status().isBadRequest)
        order(line(burger, 1, 999_999)).andExpect(status().isBadRequest)
        order(line(juice, 1, cheese)).andExpect(status().isBadRequest)
        assertUntouched()
    }

    @Test
    fun `one short ingredient returns 409 and rolls back the whole order`() {
        order(line(juice, 1), line(burger, 4), line(sandwich, 3)) // beef 0.8 + 0.3 KG > 1 KG
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
            .andExpect(jsonPath("$.message").value("Not enough quantity of Beef $tag"))
        order(line(juice, 11)).andExpect(status().isConflict)
        assertUntouched()
    }

    @Test
    fun `simultaneous orders never oversell the last ingredients or finished items`() {
        setBalance(beef, "0.300") // enough for one burger or two sandwiches, never both kinds
        val ingredientRace = race(12) { i -> order(line(if (i % 2 == 0) burger else sandwich, 1)) }
        assertEquals(setOf(201, 409), ingredientRace.toSet())
        val sold = jdbc.queryForObject(
            "SELECT sum(previous_quantity - new_quantity) FROM ingredient_stock_updates WHERE ingredient_id = $beef",
            BigDecimal::class.java
        )!!
        assertAmount("0.300", balance(beef) + sold)

        jdbc.update("UPDATE stock SET quantity = 1 WHERE item_id = $juice")
        val juiceRace = race(12) { order(line(juice, 1)) }
        assertEquals(1, juiceRace.count { it == 201 })
        assertEquals(11, juiceRace.count { it == 409 })
        assertEquals(0, juiceStock())
    }

    @Test
    fun `opposite item order does not deadlock and cancelling restores everything`() {
        setBalance(beef, "100"); setBalance(cheese, "100")
        val results = race(16) { i ->
            if (i % 2 == 0) order(line(burger, 1), line(sandwich, 1)) else order(line(sandwich, 1), line(burger, 1))
        }
        assertEquals(List(16) { 201 }, results)

        val ids = jdbc.queryForList("SELECT order_id FROM orders WHERE cafeteria_id = $cafeteriaId", Long::class.java)
        assertEquals(List(16) { 200 }, race(16) { i -> cancel(ids[i]!!) })
        assertAmount("100", balance(beef)); assertAmount("100", balance(cheese))
    }

    @Test
    fun `cancelling after recipe changes restores what was deducted, once`() {
        val id = orderId(order(line(juice, 2), line(burger, 2, cheese), line(sandwich, 1)))

        // Every way a recipe can change: amount, a dropped ingredient, a dropped recipe, a new recipe
        jdbc.update("UPDATE item_ingredients SET quantity_required = 999 WHERE item_id = $burger AND ingredient_id = $beef")
        jdbc.update("DELETE FROM item_ingredients WHERE item_id = $sandwich")
        recipe(juice, cheese, "5", "PCS", removable = false)

        // Customer and employee cancel at the same moment
        val results = race(10) { i -> if (i % 2 == 0) cancel(id) else employeeCancel(id) }
        assertEquals(1, results.count { it == 200 })
        assertEquals(9, results.count { it == 409 })

        assertUntouched()
        assertEquals(0, jdbc.queryForObject("SELECT sum(quantity) FROM stock WHERE item_id IN ($burger, $sandwich)", Int::class.java))
        assertEquals(2, movements("ORDER_DEDUCTION"))
        assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM ingredient_stock_updates WHERE order_id = $id", Int::class.java)) // 2 deductions + 2 cancel restores, none from the 9 rejected cancels
        assertEquals(2, jdbc.queryForObject("SELECT count(*) FROM ingredient_stock_updates WHERE order_id = $id AND movement_type = 'ORDER_CANCEL_RESTORE'", Int::class.java))
        cancel(id).andExpect(status().isConflict)
    }

    @Test
    fun `details and receipts keep the names and prices saved with the order`() {
        val id = orderId(order(line(burger, 1, cheese)))
        jdbc.update("UPDATE items SET name = 'Renamed $tag', price = 9.99 WHERE item_id = $burger")
        jdbc.update("UPDATE ingredients SET name = 'Renamed $tag' WHERE ingredient_id = $cheese")

        send(HttpMethod.PATCH, "/api/employee/orders/$id/accept", employee).andExpect(status().isOk)
        send(HttpMethod.POST, "/api/employee/orders/$id/confirm-payment", employee).andExpect(status().isCreated)

        val pages = mapOf(
            "$" to send(HttpMethod.GET, "/api/orders/$id", customer),
            "$[0]" to send(HttpMethod.GET, "/api/customer/receipts", customer)
        ) + mapOf("$[0] " to send(HttpMethod.GET, "/api/employee/receipts", employee))
        for ((root, response) in pages) {
            response.andExpect(status().isOk)
                .andExpect(jsonPath("${root.trim()}.items[0].itemName").value("Burger $tag"))
                .andExpect(jsonPath("${root.trim()}.items[0].unitPrice").value(3.0))
                .andExpect(jsonPath("${root.trim()}.items[0].removedIngredients[0]").value("Cheese $tag"))
        }
    }

    @Test
    fun `menu shows ingredients and availability but never quantities`() {
        setBalance(cheese, "0") // removable: burger is still available without it
        menu().andExpect(jsonPath("$.items", hasSize<Any>(3)))
            .andExpect(jsonPath("$..quantity").doesNotExist())
            .andExpect(jsonPath("$.items[1].available").value(true))
            .andExpect(jsonPath("$.items[1].ingredients[0].removable").value(false))
            .andExpect(jsonPath("$.items[1].ingredients[1].removable").value(true))
            .andExpect(jsonPath("$.items[1].ingredients[1].available").value(false))

        setBalance(beef, "0.150") // under one burger (200 G), enough for one sandwich (100 G)
        menu().andExpect(jsonPath("$.items[1].available").value(false))
            .andExpect(jsonPath("$.items[2].available").value(true))
    }

    @Test
    fun `old and new routes reach the same logic`() {
        val body = """{"cafeteriaId":$cafeteriaId,"items":[{"itemId":$juice,"quantity":1}]}"""
        val oldId = orderId(send(HttpMethod.POST, "/api/orders", customer, body))
        val newId = orderId(send(HttpMethod.POST, "/api/customer/orders", customer, body))
        send(HttpMethod.PATCH, "/api/orders/$oldId/cancel", customer).andExpect(status().isOk)
        send(HttpMethod.POST, "/api/orders/$newId/cancel", customer).andExpect(status().isOk)
        assertEquals(10, juiceStock())
    }

    // ---------- helpers ----------

    private fun send(method: HttpMethod, url: String, user: JwtAuthenticatedUser, body: String? = null): ResultActions {
        val auth = UsernamePasswordAuthenticationToken(user, null, listOf(SimpleGrantedAuthority("ROLE_${user.role}")))
        val call = request(method, url).with(authentication(auth))
        if (body != null) call.contentType(MediaType.APPLICATION_JSON).content(body)
        return mockMvc.perform(call)
    }

    private fun line(itemId: Int, quantity: Int, vararg removed: Int) =
        """{"itemId":$itemId,"quantity":$quantity,"removedIngredientIds":[${removed.joinToString()}]}"""

    private fun order(vararg lines: String) = send(HttpMethod.POST, "/api/customer/orders", customer,
        """{"cafeteriaId":$cafeteriaId,"items":[${lines.joinToString()}]}""")

    private fun cancel(id: Long) = send(HttpMethod.POST, "/api/orders/$id/cancel", customer)
    private fun employeeCancel(id: Long) = send(HttpMethod.PATCH, "/api/employee/orders/$id/cancel", employee)
    private fun menu() = send(HttpMethod.GET, "/api/customer/cafeterias/$cafeteriaId/menu", customer).andExpect(status().isOk)

    private fun orderId(result: ResultActions): Long = result.andExpect(status().isCreated).andReturn()
        .response.contentAsString.let { Regex("\"orderId\":(\\d+)").find(it)!!.groupValues[1].toLong() }

    private fun race(n: Int, call: (Int) -> ResultActions): List<Int> {
        val pool = Executors.newFixedThreadPool(n)
        val start = CountDownLatch(1)
        try {
            val calls = (0 until n).map { i -> pool.submit<Int> { start.await(); call(i).andReturn().response.status } }
            start.countDown()
            return calls.map { it.get(30, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun assertUntouched() {
        assertEquals(10, juiceStock())
        assertAmount("1.000", balance(beef))
        assertAmount("10.000", balance(cheese))
    }

    private fun assertAmount(expected: String, actual: BigDecimal) = assertEquals(0, BigDecimal(expected).compareTo(actual), "expected $expected but was $actual")
    private fun juiceStock() = jdbc.queryForObject("SELECT quantity FROM stock WHERE item_id = $juice", Int::class.java)!!
    private fun balance(id: Int) = jdbc.queryForObject("SELECT quantity FROM cafeteria_ingredients WHERE ingredient_id = $id", BigDecimal::class.java)!!
    private fun setBalance(id: Int, q: String) = jdbc.update("UPDATE cafeteria_ingredients SET quantity = ? WHERE ingredient_id = ?", BigDecimal(q), id)
    private fun movements(type: String) = jdbc.queryForObject("SELECT count(*) FROM ingredient_stock_updates WHERE cafeteria_id = $cafeteriaId AND movement_type = ?", Int::class.java, type)!!
    private fun insert(sql: String, vararg args: Any?): Long = jdbc.queryForObject(sql, Long::class.java, *args)!!

    private fun person(role: String, cafeteria: Int?): JwtAuthenticatedUser {
        val prefix = if (role == "CUSTOMER") "078" else "077"
        val email = "${role.lowercase()}$tag@example.com"
        val id = insert(
            """INSERT INTO people (full_name, phone, email, hash_password, role_id, cafeteria_id)
               VALUES (?, ?, ?, 'x', (SELECT role_id FROM roles WHERE role_name = ?), ?) RETURNING person_id""",
            "Test $role", prefix + tag, email, role, cafeteria
        )
        return JwtAuthenticatedUser(id, email, role, cafeteria)
    }

    private fun ingredient(name: String, unit: String, quantity: String): Int {
        val id = insert("INSERT INTO ingredients (name, buy_price, base_unit) VALUES (?, 1, ?) RETURNING ingredient_id", name, unit).toInt()
        jdbc.update("INSERT INTO cafeteria_ingredients (cafeteria_id, ingredient_id, quantity) VALUES (?, ?, ?)", cafeteriaId, id, BigDecimal(quantity))
        return id
    }

    private fun offeredItem(name: String, price: String, quantity: Int): Int {
        val id = insert("INSERT INTO items (name, price, active) VALUES (?, ?, true) RETURNING item_id", name, BigDecimal(price)).toInt()
        jdbc.update("INSERT INTO stock (cafeteria_id, item_id, quantity, active) VALUES (?, ?, ?, true)", cafeteriaId, id, quantity)
        return id
    }

    private fun recipe(itemId: Int, ingredientId: Int, quantity: String, unit: String, removable: Boolean) {
        jdbc.update("INSERT INTO item_ingredients (item_id, ingredient_id, quantity_required, unit, removable) VALUES (?, ?, ?, ?, ?)",
            itemId, ingredientId, BigDecimal(quantity), unit, removable)
    }
}
