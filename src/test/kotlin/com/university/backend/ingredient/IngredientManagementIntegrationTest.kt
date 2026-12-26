package com.university.backend.ingredient

import com.university.backend.security.JwtAuthenticatedUser
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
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
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Acceptance tests: admin ingredients and recipes, employee transfers, and the movement history. */
@SpringBootTest
@AutoConfigureMockMvc
class IngredientManagementIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val jdbc: JdbcTemplate
) {
    private val tag = System.nanoTime().toString().takeLast(7)
    private var cafe = 0
    private var otherCafe = 0
    private lateinit var admin: JwtAuthenticatedUser
    private lateinit var employee: JwtAuthenticatedUser
    private lateinit var otherEmployee: JwtAuthenticatedUser
    private lateinit var customer: JwtAuthenticatedUser

    @BeforeEach
    fun setUp() {
        cafe = cafeteria("Own $tag", "079$tag")
        otherCafe = cafeteria("Other $tag", "078$tag")
        admin = person("ADMIN", null, "1")
        employee = person("EMPLOYEE", cafe, "2")
        otherEmployee = person("EMPLOYEE", otherCafe, "3")
        customer = person("CUSTOMER", null, "4")
    }

    @AfterEach
    fun tearDown() {
        val ingredients = "(SELECT ingredient_id FROM ingredients WHERE name LIKE '%$tag')"
        val items = "(SELECT item_id FROM items WHERE name LIKE '%$tag')"
        jdbc.update("DELETE FROM ingredient_stock_updates WHERE ingredient_id IN $ingredients")
        jdbc.update("DELETE FROM orders WHERE cafeteria_id = $cafe")
        jdbc.update("DELETE FROM stock WHERE item_id IN $items")
        jdbc.update("DELETE FROM cafeteria_ingredients WHERE ingredient_id IN $ingredients")
        jdbc.update("DELETE FROM item_ingredients WHERE item_id IN $items")
        jdbc.update("DELETE FROM items WHERE name LIKE '%$tag'")
        jdbc.update("DELETE FROM ingredients WHERE name LIKE '%$tag'")
        jdbc.update("DELETE FROM people WHERE email LIKE '%$tag@example.com'")
        jdbc.update("DELETE FROM cafeterias WHERE cafeteria_id IN ($cafe, $otherCafe)")
    }

    // ---------- employee: transfers, local delete/restore, history ----------

    @Test
    fun `successful transfer changes both balances and creates two movements`() {
        val beef = ingredient("Beef", "KG", "10")
        pull(beef, "2.5").andExpect(status().isOk)
            .andExpect(jsonPath("$.adminNewQuantity").value(7.5))
            .andExpect(jsonPath("$.cafeteriaNewQuantity").value(2.5))

        assertAmount("7.5", central(beef)); assertAmount("2.5", local(beef))
        val rows = jdbc.queryForList("SELECT * FROM ingredient_stock_updates WHERE ingredient_id = $beef AND movement_type LIKE 'TRANSFER%' ORDER BY 1")
        assertEquals(listOf("TRANSFER_OUT", "TRANSFER_IN"), rows.map { it["movement_type"] })
        assertEquals(listOf(null, cafe), rows.map { it["cafeteria_id"] })
        assertEquals(listOf(employee.userId, employee.userId), rows.map { it["performed_by_user_id"] })
    }

    @Test
    fun `invalid and excessive transfers return 400 and change nothing`() {
        val beef = ingredient("Beef", "KG", "10")
        for (quantity in listOf("10.001", "0", "-1", "1.0001")) pull(beef, quantity).andExpect(status().isBadRequest)
        assertAmount("10", central(beef))
        assertEquals(0, count("cafeteria_ingredients WHERE ingredient_id = $beef"))
        assertEquals(1, movements(beef)) // only the starting stock
        pull(999_999, "1").andExpect(status().isNotFound)
    }

    @Test
    fun `another cafeteria gets 403 on every route`() {
        val beef = ingredient("Beef", "KG", "10")
        pull(beef, "1")
        val url = "/api/employee/cafeterias/$cafe/ingredients"
        send(GET, url, otherEmployee).andExpect(status().isForbidden)
        send(GET, "$url/history", otherEmployee).andExpect(status().isForbidden)
        send(POST, url, otherEmployee, """{"ingredientId":$beef,"quantity":1}""").andExpect(status().isForbidden)
        send(DELETE, "$url/$beef", otherEmployee).andExpect(status().isForbidden)
        send(POST, "$url/$beef", otherEmployee).andExpect(status().isForbidden)
        for (user in listOf(admin, customer)) send(GET, url, user).andExpect(status().isForbidden)
        send(GET, "/api/admin/ingredients", employee).andExpect(status().isForbidden)
        assertAmount("1", local(beef))
    }

    @Test
    fun `employees see the active central ingredients, without the price`() {
        val beef = ingredient("Beef", "KG", "10")
        val hidden = ingredient("Hidden", "KG", "1")
        send(DELETE, "/api/admin/ingredients/$hidden", admin).andExpect(status().isNoContent)

        send(GET, "/api/employee/ingredients", employee).andExpect(status().isOk)
            .andExpect(jsonPath("$[?(@.ingredientId == $beef)].stockQuantity").value(hasItem(10.0)))
            .andExpect(jsonPath("$[?(@.ingredientId == $hidden)]").isEmpty)
            .andExpect(jsonPath("$[?(@.buyPrice)]").isEmpty)
        for (user in listOf(admin, customer)) send(GET, "/api/employee/ingredients", user).andExpect(status().isForbidden)
    }

    @Test
    fun `restore and transfer both reactivate the same record`() {
        val beef = ingredient("Beef", "KG", "10")
        pull(beef, "2")
        val id = localId(beef)
        val url = "/api/employee/cafeterias/$cafe/ingredients/$beef"

        send(DELETE, url, employee).andExpect(status().isOk).andExpect(jsonPath("$.active").value(false))
        send(DELETE, url, employee).andExpect(status().isNotFound)
        send(POST, url, employee).andExpect(status().isOk)
            .andExpect(jsonPath("$.cafeteriaIngredientId").value(id))
            .andExpect(jsonPath("$.active").value(true)).andExpect(jsonPath("$.quantity").value(2.0))

        send(DELETE, url, employee)
        pull(beef, "1").andExpect(status().isOk).andExpect(jsonPath("$.active").value(true))
        assertEquals(id, localId(beef)); assertAmount("3", local(beef))
    }

    @Test
    fun `local delete is blocked only while this cafeteria offers an active item that uses it`() {
        val beef = ingredient("Beef", "KG", "10")
        val burger = item("Burger", recipeLine(beef, "200", "G"))
        pull(beef, "2"); offer(cafe, burger)
        val url = "/api/employee/cafeterias/$cafe/ingredients/$beef"
        send(DELETE, url, employee).andExpect(status().isConflict).andExpect(jsonPath("$.message").value(containsString("Burger $tag")))

        jdbc.update("UPDATE stock SET active = false WHERE item_id = $burger")
        send(DELETE, url, employee).andExpect(status().isOk)
    }

    @Test
    fun `simultaneous transfers never take more than the central stock`() {
        val beef = ingredient("Beef", "KG", "10")
        val results = race(12) { i -> pull(beef, "3", if (i % 2 == 0) employee else otherEmployee) }
        assertEquals(3, results.count { it == 200 }); assertEquals(9, results.count { it == 400 })
        assertAmount("1", central(beef))
        assertAmount("9", jdbc.queryForObject("SELECT sum(quantity) FROM cafeteria_ingredients WHERE ingredient_id = $beef", BigDecimal::class.java)!!)
        assertEquals(1 + 3 * 2, movements(beef))
    }

    @Test
    fun `history shows each cafeteria its own movements and the admin all of them, orders included`() {
        val beef = ingredient("Beef", "KG", "10")
        val burger = item("Burger", recipeLine(beef, "200", "G"))
        pull(beef, "2"); pull(beef, "1", otherEmployee); offer(cafe, burger)
        val body = """{"cafeteriaId":$cafe,"items":[{"itemId":$burger,"quantity":2}]}"""
        val orderId = id(send(POST, "/api/customer/orders", customer, body), "orderId")
        send(POST, "/api/orders/$orderId/cancel", customer).andExpect(status().isOk)

        send(GET, "/api/employee/cafeterias/$cafe/ingredients/history", employee).andExpect(status().isOk)
            .andExpect(jsonPath("$", hasSize<Any>(3))) // transfer in + order deduction + cancel restore
            .andExpect(jsonPath("$[0].movementType").value("ORDER_CANCEL_RESTORE")).andExpect(jsonPath("$[0].orderId").value(orderId))
            .andExpect(jsonPath("$[0].changedQuantity").value(0.4)).andExpect(jsonPath("$[0].performedByUserId").value(customer.userId))
            .andExpect(jsonPath("$[1].movementType").value("ORDER_DEDUCTION")).andExpect(jsonPath("$[1].orderId").value(orderId))
            .andExpect(jsonPath("$[1].changedQuantity").value(-0.4)).andExpect(jsonPath("$[1].performedByUserId").value(customer.userId))
            .andExpect(jsonPath("$[2].movementType").value("TRANSFER_IN"))
        send(GET, "/api/admin/ingredients/history", admin).andExpect(status().isOk)
            .andExpect(jsonPath("$[?(@.ingredientId == $beef)]", hasSize<Any>(7)))
        assertAmount("2", local(beef))
    }

    // ---------- admin: ingredients ----------

    @Test
    fun `admin lists, updates, deletes and restores ingredients`() {
        val salt = ingredient("Salt", "KG", "0")
        val url = "/api/admin/ingredients/$salt"
        // No recipe or movement yet, so the unit can still change
        send(PUT, url, admin, """{"name":"Sea salt $tag","buyPrice":2.5,"baseUnit":"G"}""").andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Sea salt $tag")).andExpect(jsonPath("$.baseUnit").value("G"))
        send(PUT, url, admin, """{"name":"Sea salt $tag","buyPrice":2.5,"baseUnit":"G","quantityToAdd":50}""").andExpect(status().isOk)
        assertEquals(1, movements(salt))
        send(PUT, url, admin, """{"name":"Sea salt $tag","buyPrice":2.5,"baseUnit":"KG"}""").andExpect(status().isConflict)

        send(DELETE, url, admin).andExpect(status().isNoContent)
        send(GET, "/api/admin/ingredients", admin).andExpect(jsonPath("$[*].ingredientId", not(hasItem(salt))))
        send(GET, "/api/admin/ingredients?includeDeleted=true", admin).andExpect(jsonPath("$[*].ingredientId", hasItem(salt)))
        create("SEA SALT", "KG", "0").andExpect(status().isConflict).andExpect(jsonPath("$.message").value(containsString("Restore it")))
        send(POST, url, admin).andExpect(status().isOk).andExpect(jsonPath("$.active").value(true)).andExpect(jsonPath("$.stockQuantity").value(50.0))
    }

    @Test
    fun `updating an ingredient adds to the central stock and never lowers it`() {
        val beef = ingredient("Beef", "KG", "10")
        fun update(field: String) = send(
            PUT, "/api/admin/ingredients/$beef", admin, """{"name":"Beef $tag","buyPrice":2,"baseUnit":"KG"$field}"""
        )

        update(""","quantityToAdd":5""").andExpect(status().isOk).andExpect(jsonPath("$.stockQuantity").value(15.0))
        update(""","quantityToAdd":-3""").andExpect(status().isBadRequest)
        update("").andExpect(status().isOk)
        update(""","quantityToAdd":0""").andExpect(status().isOk)
        // The old field is ignored, so a form that still sends it cannot change the stock
        update(""","stockQuantity":1""").andExpect(status().isOk)
        assertAmount("15", central(beef))
        assertEquals(2, movements(beef)) // the starting stock and the 5 KG
    }

    @Test
    fun `adding stock during transfers loses nothing`() {
        val beef = ingredient("Beef", "KG", "10")
        val results = race(12) { i ->
            if (i % 2 == 0) pull(beef, "1")
            else send(PUT, "/api/admin/ingredients/$beef", admin, """{"name":"Beef $tag","buyPrice":2,"baseUnit":"KG","quantityToAdd":2}""")
        }
        assertEquals(12, results.count { it == 200 })
        assertAmount("16", central(beef)); assertAmount("6", local(beef)) // 10 + 6*2 - 6*1
    }

    @Test
    fun `the same name in different letter case is created only once`() {
        repeat(6) { round ->
            val results = race(6) { i -> create(if (i % 2 == 0) "Salt$round" else "SALT$round", "KG", "0") }
            assertEquals(1, results.count { it == 201 }); assertEquals(5, results.count { it == 409 })
        }
    }

    @Test
    fun `invalid ingredients are rejected`() {
        create("Bad", "KG", "-1").andExpect(status().isBadRequest)
        create("Bad", "SPOON", "1").andExpect(status().isBadRequest)
        send(POST, "/api/admin/ingredients", admin, """{"name":" ","buyPrice":1,"baseUnit":"KG"}""").andExpect(status().isBadRequest)
        send(PUT, "/api/admin/ingredients/999999", admin, """{"name":"X $tag","buyPrice":1,"baseUnit":"KG"}""").andExpect(status().isNotFound)
        assertEquals(0, count("ingredients WHERE name LIKE '%$tag'"))
    }

    // ---------- admin: recipes ----------

    @Test
    fun `items with and without a recipe, and a used ingredient cannot be deleted`() {
        val beef = ingredient("Beef", "KG", "10"); val cheese = ingredient("Cheese", "PCS", "20")
        pull(cheese, "5")
        send(POST, "/api/admin/items", admin, """{"name":"Juice $tag","price":1.5}""").andExpect(status().isCreated)
            .andExpect(jsonPath("$.ingredients", hasSize<Any>(0)))
        val burger = item("Burger", recipeLine(beef, "200", "G"), recipeLine(cheese, "1", "PCS", true))
        send(GET, "/api/admin/items/$burger", admin)
            .andExpect(jsonPath("$.ingredients[0].isRemovable").value(false)).andExpect(jsonPath("$.ingredients[1].isRemovable").value(true))

        send(DELETE, "/api/admin/ingredients/$cheese", admin).andExpect(status().isConflict)
            .andExpect(jsonPath("$.message").value("Cheese $tag cannot be deleted because these active items use it: Burger $tag"))

        recipe(burger, recipeLine(beef, "150", "G")).andExpect(status().isOk).andExpect(jsonPath("$.ingredients", hasSize<Any>(1)))
            .andExpect(jsonPath("$.ingredients[0].quantity").value(150.0))
        assertAmount("15", central(cheese)); assertAmount("5", local(cheese))
        send(DELETE, "/api/admin/ingredients/$cheese", admin).andExpect(status().isNoContent)

        // An ingredient used only by a deleted item can be deleted
        send(DELETE, "/api/admin/items/$burger", admin).andExpect(status().isNoContent)
        send(DELETE, "/api/admin/ingredients/$beef", admin).andExpect(status().isNoContent)
    }

    @Test
    fun `omitted ingredients keep the recipe and an empty list removes it`() {
        val beef = ingredient("Beef", "KG", "10")
        val burger = item("Burger", recipeLine(beef, "200", "G"))
        val url = "/api/admin/items/$burger"
        send(PUT, url, admin, """{"name":"Burger $tag","price":4}""").andExpect(status().isOk)
            .andExpect(jsonPath("$.price").value(4.0)).andExpect(jsonPath("$.ingredients", hasSize<Any>(1)))
        send(PUT, url, admin, """{"name":"Burger $tag","price":4,"ingredients":[]}""").andExpect(status().isOk)
            .andExpect(jsonPath("$.ingredients", hasSize<Any>(0)))
        assertAmount("10", central(beef))
        send(PUT, "$url/recipe", admin, "{}").andExpect(status().isBadRequest) // here the list is required
    }

    @Test
    fun `an invalid recipe is rejected and the item is not saved either`() {
        val beef = ingredient("Beef", "KG", "10"); val gone = ingredient("Gone", "KG", "0")
        send(DELETE, "/api/admin/ingredients/$gone", admin)
        val burger = item("Burger", recipeLine(beef, "200", "G"))
        val invalid = listOf(
            listOf(recipeLine(999_999, "1", "G")), listOf(recipeLine(gone, "1", "G")), listOf(recipeLine(beef, "0", "G")),
            listOf(recipeLine(beef, "-5", "G")), listOf(recipeLine(beef, "1", "ML")), listOf(recipeLine(beef, "1", "G"), recipeLine(beef, "2", "G"))
        )
        for (lines in invalid) {
            val json = lines.joinToString()
            send(POST, "/api/admin/items", admin, """{"name":"New $tag","price":1,"ingredients":[$json]}""").andExpect(status().isBadRequest)
            send(PUT, "/api/admin/items/$burger", admin, """{"name":"Renamed $tag","price":9,"ingredients":[$json]}""").andExpect(status().isBadRequest)
            recipe(burger, *lines.toTypedArray()).andExpect(status().isBadRequest)
        }
        assertEquals(0, count("items WHERE name IN ('New $tag', 'Renamed $tag')"))
        assertAmount("200", jdbc.queryForObject("SELECT quantity_required FROM item_ingredients WHERE item_id = $burger", BigDecimal::class.java)!!)
    }

    @Test
    fun `an ingredient cannot be deleted while a recipe is adding it`() {
        repeat(8) { round ->
            val x = ingredient("X$round", "KG", "0"); val burger = item("Item$round")
            race(2) { i -> if (i == 0) recipe(burger, recipeLine(x, "1", "G")) else send(DELETE, "/api/admin/ingredients/$x", admin) }
            assertEquals(0, count("item_ingredients r JOIN ingredients i USING (ingredient_id) WHERE r.item_id = $burger AND NOT i.active"))
        }
    }

    // ---------- helpers ----------

    private fun send(method: HttpMethod, url: String, user: JwtAuthenticatedUser, body: String? = null): ResultActions {
        val auth = UsernamePasswordAuthenticationToken(user, null, listOf(SimpleGrantedAuthority("ROLE_${user.role}")))
        val call = request(method, url).with(authentication(auth))
        if (body != null) call.contentType(MediaType.APPLICATION_JSON).content(body)
        return mockMvc.perform(call)
    }

    private fun id(result: ResultActions, field: String): Int = result.andExpect(status().isCreated).andReturn()
        .response.contentAsString.let { Regex("\"$field\":(\\d+)").find(it)!!.groupValues[1].toInt() }

    private fun create(name: String, unit: String, stock: String) =
        send(POST, "/api/admin/ingredients", admin, """{"name":"$name $tag","buyPrice":1,"baseUnit":"$unit","stockQuantity":$stock}""")

    private fun ingredient(name: String, unit: String, stock: String) = id(create(name, unit, stock), "ingredientId")

    private fun recipeLine(id: Int, quantity: String, unit: String, removable: Boolean = false) =
        """{"ingredientId":$id,"quantity":$quantity,"unit":"$unit","isRemovable":$removable}"""

    private fun item(name: String, vararg lines: String) =
        id(send(POST, "/api/admin/items", admin, """{"name":"$name $tag","price":3,"ingredients":[${lines.joinToString()}]}"""), "itemId")

    private fun recipe(itemId: Int, vararg lines: String) =
        send(PUT, "/api/admin/items/$itemId/recipe", admin, """{"ingredients":[${lines.joinToString()}]}""")

    private fun pull(id: Int, quantity: String, user: JwtAuthenticatedUser = employee) =
        send(POST, "/api/employee/cafeterias/${user.cafeteriaId}/ingredients", user, """{"ingredientId":$id,"quantity":$quantity}""")

    private fun offer(cafeteria: Int, item: Int) =
        jdbc.update("INSERT INTO stock (cafeteria_id, item_id, quantity, active) VALUES ($cafeteria, $item, 0, true)")

    private fun race(n: Int, call: (Int) -> ResultActions): List<Int> {
        val pool = Executors.newFixedThreadPool(n); val start = CountDownLatch(1)
        try {
            val calls = (0 until n).map { i -> pool.submit<Int> { start.await(); call(i).andReturn().response.status } }
            start.countDown()
            return calls.map { it.get(30, TimeUnit.SECONDS) }
        } finally { pool.shutdownNow() }
    }

    private fun assertAmount(expected: String, actual: BigDecimal) = assertEquals(0, BigDecimal(expected).compareTo(actual), "expected $expected but was $actual")
    private fun count(from: String) = jdbc.queryForObject("SELECT count(*) FROM $from", Int::class.java)!!
    private fun movements(id: Int) = count("ingredient_stock_updates WHERE ingredient_id = $id")
    private fun central(id: Int) = jdbc.queryForObject("SELECT stock_quantity FROM ingredients WHERE ingredient_id = $id", BigDecimal::class.java)!!
    private fun local(id: Int) = jdbc.queryForObject("SELECT quantity FROM cafeteria_ingredients WHERE ingredient_id = $id AND cafeteria_id = $cafe", BigDecimal::class.java)!!
    private fun localId(id: Int) = jdbc.queryForObject("SELECT cafeteria_ingredient_id FROM cafeteria_ingredients WHERE ingredient_id = $id AND cafeteria_id = $cafe", Int::class.java)!!
    private fun cafeteria(name: String, phone: String) =
        jdbc.queryForObject("INSERT INTO cafeterias (name, phone, created_at) VALUES (?, ?, now()) RETURNING cafeteria_id", Int::class.java, name, phone)!!

    private fun person(role: String, cafeteria: Int?, digit: String): JwtAuthenticatedUser {
        val email = "u$digit$tag@example.com"
        val id = jdbc.queryForObject(
            """INSERT INTO people (full_name, phone, email, hash_password, role_id, cafeteria_id)
               VALUES (?, ?, ?, 'x', (SELECT role_id FROM roles WHERE role_name = ?), ?) RETURNING person_id""",
            Long::class.java, "Test $role", "077$digit${tag.takeLast(6)}", email, role, cafeteria
        )!!
        return JwtAuthenticatedUser(id, email, role, cafeteria)
    }
}
