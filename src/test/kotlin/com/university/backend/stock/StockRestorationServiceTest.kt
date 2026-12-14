package com.university.backend.stock

import com.university.backend.order.Order
import com.university.backend.order.OrderItem
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*

class StockRestorationServiceTest {

    private val stockRepository = mock(StockRepository::class.java)
    private val service = StockRestorationService(stockRepository)

    @Test
    fun `should restore stock quantity for one order item`() {
        val stock = Stock(stockId = 1, quantity = 10)

        val orderItem = OrderItem().apply {
            quantity = 5
            this.stock = stock
        }

        val order = Order().apply {
            items.add(orderItem)
        }

        `when`(stockRepository.findByIdForUpdate(1))
            .thenReturn(stock)

        service.restoreOrderStock(order)

        assertEquals(15, stock.quantity)
        verify(stockRepository).findByIdForUpdate(1)
    }

    @Test
    fun `should restore stock quantities for multiple order items`() {
        val stock1 = Stock(stockId = 1, quantity = 10)
        val stock2 = Stock(stockId = 2, quantity = 20)

        val order = Order().apply {
            items.add(OrderItem().apply {
                quantity = 3
                stock = stock1
            })

            items.add(OrderItem().apply {
                quantity = 5
                stock = stock2
            })
        }

        `when`(stockRepository.findByIdForUpdate(1))
            .thenReturn(stock1)

        `when`(stockRepository.findByIdForUpdate(2))
            .thenReturn(stock2)

        service.restoreOrderStock(order)

        assertEquals(13, stock1.quantity)
        assertEquals(25, stock2.quantity)

        verify(stockRepository).findByIdForUpdate(1)
        verify(stockRepository).findByIdForUpdate(2)
    }

    @Test
    fun `should reject zero quantity`() {
        val stock = Stock(stockId = 1, quantity = 10)

        val order = Order().apply {
            items.add(OrderItem().apply {
                quantity = 0
                this.stock = stock
            })
        }

        assertThrows<IllegalArgumentException> {
            service.restoreOrderStock(order)
        }

        assertEquals(10, stock.quantity)
        verifyNoInteractions(stockRepository)
    }

    @Test
    fun `should reject negative quantity`() {
        val stock = Stock(stockId = 1, quantity = 10)

        val order = Order().apply {
            items.add(OrderItem().apply {
                quantity = -5
                this.stock = stock
            })
        }

        assertThrows<IllegalArgumentException> {
            service.restoreOrderStock(order)
        }

        assertEquals(10, stock.quantity)
        verifyNoInteractions(stockRepository)
    }

    @Test
    fun `should reject order item without stock`() {
        val order = Order().apply {
            items.add(OrderItem().apply {
                quantity = 5
                stock = null
            })
        }

        assertThrows<IllegalStateException> {
            service.restoreOrderStock(order)
        }

        verifyNoInteractions(stockRepository)
    }

    @Test
    fun `should reject when stock does not exist`() {
        val order = Order().apply {
            items.add(OrderItem().apply {
                quantity = 5
                stock = Stock(stockId = 1, quantity = 10)
            })
        }

        `when`(stockRepository.findByIdForUpdate(1))
            .thenReturn(null)

        assertThrows<IllegalStateException> {
            service.restoreOrderStock(order)
        }
    }

    @Test
    fun `should reject quantity overflow`() {
        val stock = Stock(
            stockId = 1,
            quantity = Int.MAX_VALUE
        )

        val order = Order().apply {
            items.add(OrderItem().apply {
                quantity = 1
                this.stock = stock
            })
        }

        `when`(stockRepository.findByIdForUpdate(1))
            .thenReturn(stock)

        assertThrows<IllegalStateException> {
            service.restoreOrderStock(order)
        }

        assertEquals(Int.MAX_VALUE, stock.quantity)
    }
}
