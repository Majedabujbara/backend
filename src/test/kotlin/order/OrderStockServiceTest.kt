package com.university.backend.order

import com.university.backend.item.Item
import com.university.backend.stock.Stock
import com.university.backend.stock.StockRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

class OrderStockServiceTest {

    private val stockRepository =
        mock(StockRepository::class.java)

    private val service =
        OrderStockService(stockRepository)

    @Test
    fun `deduct requested quantity from stock`() {
        val stock = Stock(stockId = 1, quantity = 10)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(stock)

        val result = service.deductStock(1, mapOf(5 to 7))

        assertEquals(3, stock.quantity)
        assertSame(stock, result[5])
    }

    @Test
    fun `allow stock quantity to reach zero`() {
        val stock = Stock(stockId = 1, quantity = 10)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(stock)

        service.deductStock(1, mapOf(5 to 10))

        assertEquals(0, stock.quantity)
    }

    @Test
    fun `reject insufficient stock without deduction`() {
        val stock = Stock(stockId = 1, quantity = 10)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(stock)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, mapOf(5 to 11))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals(
            "Requested quantity is not available",
            exception.reason
        )
        assertEquals(10, stock.quantity)
    }

    @Test
    fun `reject zero requested quantity`() {
        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, mapOf(5 to 0))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(stockRepository)
    }

    @Test
    fun `reject negative requested quantity`() {
        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, mapOf(5 to -5))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(stockRepository)
    }

    @Test
    fun `reject empty order`() {
        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, emptyMap())
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(stockRepository)
    }

    @Test
    fun `reject inactive stock`() {
        val stock = Stock(
            stockId = 1,
            quantity = 10,
            active = false
        )

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(stock)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, mapOf(5 to 7))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals(10, stock.quantity)
    }

    @Test
    fun `reject missing stock record`() {
        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(null)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, mapOf(5 to 7))
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
    }

    @Test
    fun `do not deduct any stock if one item is unavailable`() {
        val firstStock = Stock(stockId = 1, quantity = 10)
        val secondStock = Stock(stockId = 2, quantity = 2)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(firstStock)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 8)
        ).thenReturn(secondStock)

        assertThrows(ResponseStatusException::class.java) {
            service.deductStock(
                1,
                mapOf(5 to 7, 8 to 5)
            )
        }

        assertEquals(10, firstStock.quantity)
        assertEquals(2, secondStock.quantity)
    }

    @Test
    fun `lock stock records in consistent item order`() {
        val firstStock = Stock(stockId = 1, quantity = 10)
        val secondStock = Stock(stockId = 2, quantity = 10)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(firstStock)

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 8)
        ).thenReturn(secondStock)

        service.deductStock(
            1,
            linkedMapOf(8 to 2, 5 to 3)
        )

        val order = inOrder(stockRepository)

        order.verify(stockRepository)
            .findByCafeteriaAndItemForUpdate(1, 5)

        order.verify(stockRepository)
            .findByCafeteriaAndItemForUpdate(1, 8)

        assertEquals(7, firstStock.quantity)
        assertEquals(8, secondStock.quantity)
    }

    @Test
    fun `insufficient stock message names the item`() {
        val stock = Stock(
            stockId = 1,
            item = Item(itemId = 5, name = "Lemon Juice"),
            quantity = 2
        )

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(stock)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            service.deductStock(1, mapOf(5 to 3))
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals("Not enough quantity of Lemon Juice", exception.reason)
        assertEquals(2, stock.quantity)
    }

    @Test
    fun `item deleted from the catalog can still be ordered while stock remains`() {
        val stock = Stock(
            stockId = 1,
            item = Item(itemId = 5, name = "Old Donut", active = false),
            quantity = 2
        )

        `when`(
            stockRepository.findByCafeteriaAndItemForUpdate(1, 5)
        ).thenReturn(stock)

        val result = service.deductStock(1, mapOf(5 to 2))

        assertEquals(0, stock.quantity)
        assertSame(stock, result[5])
    }
}