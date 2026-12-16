
package com.university.backend.order

import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest
class OrderStockIntegrationTest {

    @Autowired
    private lateinit var service: OrderStockService

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @PersistenceContext
    private lateinit var entityManager: EntityManager

    private var cafeteriaId: Int = 0
    private var itemId: Int = 0
    private var stockId: Int = 0

    @BeforeEach
    fun setUp() {
        cafeteriaId = jdbcTemplate.queryForObject(
            """
            SELECT cafeteria_id
            FROM cafeterias
            WHERE deleted_at IS NULL
            ORDER BY cafeteria_id
            LIMIT 1
            """.trimIndent(),
            Int::class.javaObjectType
        )!!

        itemId = jdbcTemplate.queryForObject(
            """
            INSERT INTO items (name, price, active)
            VALUES (?, 3.50, true)
            RETURNING item_id
            """.trimIndent(),
            Int::class.javaObjectType,
            "Stock Test ${UUID.randomUUID()}"
        )!!

        stockId = jdbcTemplate.queryForObject(
            """
            INSERT INTO stock
                (cafeteria_id, item_id, quantity, active)
            VALUES (?, ?, 10, true)
            RETURNING stock_id
            """.trimIndent(),
            Int::class.javaObjectType,
            cafeteriaId,
            itemId
        )!!
    }

    @AfterEach
    fun cleanUp() {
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
    }

    private fun currentQuantity(): Int {
        return jdbcTemplate.queryForObject(
            "SELECT quantity FROM stock WHERE stock_id = ?",
            Int::class.javaObjectType,
            stockId
        )!!
    }

    @Test
    fun `stock deduction is persisted in database`() {

        transactionTemplate.executeWithoutResult {
            service.deductStock(
                cafeteriaId,
                mapOf(itemId to 7)
            )
        }

        assertEquals(3, currentQuantity())
    }

    @Test
    fun `concurrent orders cannot oversell stock`() {

        val executor = Executors.newFixedThreadPool(2)
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)

        val request = Callable<Boolean> {
            try {
                transactionTemplate.executeWithoutResult {

                    ready.countDown()

                    check(
                        start.await(10, TimeUnit.SECONDS)
                    )

                    service.deductStock(
                        cafeteriaId,
                        mapOf(itemId to 7)
                    )
                }

                true

            } catch (exception: ResponseStatusException) {

                assertEquals(
                    HttpStatus.BAD_REQUEST,
                    exception.statusCode
                )

                assertTrue(
                    exception.reason!!.startsWith("Not enough quantity of Stock Test "),
                    "unexpected message: ${exception.reason}"
                )

                false
            }
        }

        try {
            val first = executor.submit(request)
            val second = executor.submit(request)

            assertTrue(
                ready.await(10, TimeUnit.SECONDS)
            )

            start.countDown()

            val results = listOf(
                first.get(30, TimeUnit.SECONDS),
                second.get(30, TimeUnit.SECONDS)
            )

            assertEquals(1, results.count { it })
            assertEquals(1, results.count { !it })

            assertEquals(3, currentQuantity())

        } finally {
            start.countDown()
            executor.shutdownNow()
            executor.awaitTermination(
                30,
                TimeUnit.SECONDS
            )
        }
    }

    @Test
    fun `stock deduction rolls back when transaction fails`() {

        assertThrows(IllegalStateException::class.java) {

            transactionTemplate.executeWithoutResult {

                service.deductStock(
                    cafeteriaId,
                    mapOf(itemId to 7)
                )

                entityManager.flush()

                assertEquals(3, currentQuantity())

                throw IllegalStateException(
                    "Simulated order creation failure"
                )
            }
        }

        assertEquals(10, currentQuantity())
    }
}
