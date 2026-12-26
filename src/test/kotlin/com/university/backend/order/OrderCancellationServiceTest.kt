package com.university.backend.order

import com.university.backend.stock.StockRestorationService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

class OrderCancellationServiceTest {

    private val orderRepository = mock(OrderRepository::class.java)
    private val stockRestorationService =
        mock(StockRestorationService::class.java)

    private val orderIngredientService =
        mock(OrderIngredientService::class.java)

    private val service = OrderCancellationService(
        orderRepository,
        stockRestorationService,
        orderIngredientService
    )

    @Test
    fun `should cancel pending order and restore stock`() {
        val oldTime = LocalDateTime.of(2020, 1, 1, 0, 0)

        val order = Order().apply {
            id = 1L
            status = OrderStatus.PENDING
            updatedAt = oldTime
        }

        `when`(orderRepository.findByIdForUpdate(1L))
            .thenReturn(order)

        val result = service.cancelOrder(1L)

        assertEquals(OrderStatus.CANCELLED, result.status)
        assertNotEquals(oldTime, result.updatedAt)

        verify(orderRepository).findByIdForUpdate(1L)
        verify(stockRestorationService).restoreOrderStock(order)
        verify(orderIngredientService).restore(order)
    }

    @Test
    fun `should reject cancellation of accepted order`() {
        val order = Order().apply {
            id = 1L
            status = OrderStatus.ACCEPTED
        }

        `when`(orderRepository.findByIdForUpdate(1L))
            .thenReturn(order)

        val exception = assertThrows<ResponseStatusException> {
            service.cancelOrder(1L)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)

        verifyNoInteractions(stockRestorationService)
    }

    @Test
    fun `should reject cancellation of completed order`() {
        val order = Order().apply {
            id = 1L
            status = OrderStatus.COMPLETED
        }

        `when`(orderRepository.findByIdForUpdate(1L))
            .thenReturn(order)

        val exception = assertThrows<ResponseStatusException> {
            service.cancelOrder(1L)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)

        verifyNoInteractions(stockRestorationService)
    }

    @Test
    fun `should reject cancellation of already cancelled order`() {
        val order = Order().apply {
            id = 1L
            status = OrderStatus.CANCELLED
        }

        `when`(orderRepository.findByIdForUpdate(1L))
            .thenReturn(order)

        val exception = assertThrows<ResponseStatusException> {
            service.cancelOrder(1L)
        }

        assertEquals(HttpStatus.CONFLICT, exception.statusCode)

        verifyNoInteractions(stockRestorationService)
    }

    @Test
    fun `should return not found when order does not exist`() {
        `when`(orderRepository.findByIdForUpdate(1L))
            .thenReturn(null)

        val exception = assertThrows<ResponseStatusException> {
            service.cancelOrder(1L)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)

        verifyNoInteractions(stockRestorationService)
    }

    @Test
    fun `should restore stock only once when cancellation succeeds`() {
        val order = Order().apply {
            id = 1L
            status = OrderStatus.PENDING
        }

        `when`(orderRepository.findByIdForUpdate(1L))
            .thenReturn(order)

        service.cancelOrder(1L)

        verify(stockRestorationService, times(1))
            .restoreOrderStock(order)
    }
}
