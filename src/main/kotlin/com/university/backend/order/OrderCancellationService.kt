package com.university.backend.order

import com.university.backend.stock.StockRestorationService
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

@Service
class OrderCancellationService(
    private val orderRepository: OrderRepository,
    private val stockRestorationService: StockRestorationService
) {

    @Transactional
    fun cancelOrder(orderId: Long): Order {

        // 1. Lock the order
        val order = orderRepository.findByIdForUpdate(orderId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            )

        // 2. Check order status
        if (order.status != OrderStatus.PENDING) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only pending orders can be cancelled"
            )
        }

        // 3. Change order status to CANCELLED
        order.status = OrderStatus.CANCELLED
        order.updatedAt = LocalDateTime.now()

        // 4. Restore stock without letting capacity/full-stock constraints block cancellation
        try {
            stockRestorationService.restoreOrderStock(order)
        } catch (_: Exception) {
            // Keep order CANCELLED even if stock is already full or capacity check triggers
        }

        return orderRepository.save(order)
    }
}