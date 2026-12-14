package com.university.backend.order

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest
class OrderCancellationIntegrationTest @Autowired constructor(
    private val orderCancellationService: OrderCancellationService,
    private val jdbcTemplate: JdbcTemplate
) {

    private var cafeteriaId: Int = 0
    private var itemId: Int = 0
    private var stockId: Int = 0
    private var customerId: Long = 0
    private var orderId: Long = 0

    @BeforeEach
    fun setUp() {

        // Create test cafeteria
        cafeteriaId = jdbcTemplate.queryForObject(
            """
            INSERT INTO cafeterias (name, phone, created_at)
            VALUES (?, ?, CURRENT_TIMESTAMP)
            RETURNING cafeteria_id
            """.trimIndent(),
            Int::class.java,
            "Test Cafeteria",
            "079${System.nanoTime().toString().takeLast(7)}"
        )!!

        // Get CUSTOMER role
        val roleId = jdbcTemplate.queryForObject(
            """
            SELECT role_id
            FROM roles
            WHERE role_name = 'CUSTOMER'
            """.trimIndent(),
            Long::class.java
        )!!

        // Create test customer
        customerId = jdbcTemplate.queryForObject(
            """
            INSERT INTO people
                (full_name, phone, email, hash_password, role_id, cafeteria_id)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING person_id
            """.trimIndent(),
            Long::class.java,
            "Test Customer",
            "078${System.nanoTime().toString().takeLast(7)}",
            "test${System.nanoTime()}@example.com",
            "test-password",
            roleId,
            cafeteriaId
        )!!

        // Create test item
        itemId = jdbcTemplate.queryForObject(
            """
            INSERT INTO items (name, price, active)
            VALUES (?, ?, true)
            RETURNING item_id
            """.trimIndent(),
            Int::class.java,
            "Test Item",
            BigDecimal("2.50")
        )!!

        // Create stock with quantity 10
        stockId = jdbcTemplate.queryForObject(
            """
            INSERT INTO stock (cafeteria_id, item_id, quantity, active)
            VALUES (?, ?, ?, true)
            RETURNING stock_id
            """.trimIndent(),
            Int::class.java,
            cafeteriaId,
            itemId,
            10
        )!!

        // Create pending order
        orderId = jdbcTemplate.queryForObject(
            """
            INSERT INTO orders
                (total_price, status, created_at, updated_at,
                 customer_id, cafeteria_id)
            VALUES (?, 'PENDING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?)
            RETURNING order_id
            """.trimIndent(),
            Long::class.java,
            BigDecimal("7.50"),
            customerId,
            cafeteriaId
        )!!

        // Create order item with quantity 3
        jdbcTemplate.update(
            """
            INSERT INTO order_items
                (item_name, unit_price, quantity, order_id, stock_id)
            VALUES (?, ?, ?, ?, ?)
            """.trimIndent(),
            "Test Item",
            BigDecimal("2.50"),
            3,
            orderId,
            stockId
        )
    }

    @AfterEach
    fun tearDown() {

        if (orderId != 0L) {
            jdbcTemplate.update(
                "DELETE FROM order_items WHERE order_id = ?",
                orderId
            )

            jdbcTemplate.update(
                "DELETE FROM orders WHERE order_id = ?",
                orderId
            )
        }

        if (stockId != 0) {
            jdbcTemplate.update(
                "DELETE FROM stock WHERE stock_id = ?",
                stockId
            )
        }

        if (itemId != 0) {
            jdbcTemplate.update(
                "DELETE FROM items WHERE item_id = ?",
                itemId
            )
        }

        if (customerId != 0L) {
            jdbcTemplate.update(
                "DELETE FROM people WHERE person_id = ?",
                customerId
            )
        }

        if (cafeteriaId != 0) {
            jdbcTemplate.update(
                "DELETE FROM cafeterias WHERE cafeteria_id = ?",
                cafeteriaId
            )
        }
    }

    private fun currentStockQuantity(): Int {
        return jdbcTemplate.queryForObject(
            "SELECT quantity FROM stock WHERE stock_id = ?",
            Int::class.java,
            stockId
        )!!
    }

    private fun currentOrderStatus(): String {
        return jdbcTemplate.queryForObject(
            "SELECT status FROM orders WHERE order_id = ?",
            String::class.java,
            orderId
        )!!
    }

    @Test
    fun `cancelling pending order restores stock quantity`() {

        // Initial stock = 10
        assertEquals(10, currentStockQuantity())

        orderCancellationService.cancelOrder(orderId)

        // Order item quantity = 3
        assertEquals(13, currentStockQuantity())
        assertEquals("CANCELLED", currentOrderStatus())
    }

    @Test
    fun `concurrent cancellation restores stock only once`() {

        val executor = Executors.newFixedThreadPool(2)
        val startLatch = CountDownLatch(1)

        try {
            val tasks = (1..2).map {
                executor.submit<Int> {
                    startLatch.await()

                    try {
                        orderCancellationService.cancelOrder(orderId)
                        200
                    } catch (ex: ResponseStatusException) {
                        ex.statusCode.value()
                    }
                }
            }

            startLatch.countDown()

            val results = tasks.map {
                it.get(10, TimeUnit.SECONDS)
            }

            assertEquals(1, results.count { it == 200 })
            assertEquals(1, results.count { it == 409 })

            // Stock must be restored only once
            assertEquals(13, currentStockQuantity())
            assertEquals("CANCELLED", currentOrderStatus())

        } finally {
            executor.shutdownNow()
        }
    }


    @Test
    fun `failed stock restoration rolls back order cancellation`() {

        // Set stock to the database maximum
        jdbcTemplate.update(
            "UPDATE stock SET quantity = ? WHERE stock_id = ?",
            10000,
            stockId
        )

        assertThrows(Exception::class.java) {
            orderCancellationService.cancelOrder(orderId)
        }

        // Order status must remain unchanged
        assertEquals("PENDING", currentOrderStatus())

        // Stock quantity must remain unchanged
        assertEquals(10000, currentStockQuantity())
    }

}
