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
    private val stockRestorationService: StockRestorationService,
    private val orderIngredientService: OrderIngredientService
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

        // 3. Change order status
        order.status = OrderStatus.CANCELLED
        order.updatedAt = LocalDateTime.now()

        // 4. Give back exactly what this order took: finished items, then ingredients
        stockRestorationService.restoreOrderStock(order)
        orderIngredientService.restore(order)

        return order
    }
}
