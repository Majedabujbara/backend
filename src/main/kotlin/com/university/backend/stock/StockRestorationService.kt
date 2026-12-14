package com.university.backend.stock

import com.university.backend.order.Order
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class StockRestorationService(
    private val stockRepository: StockRepository
) {

    @Transactional
    fun restoreOrderStock(order: Order) {

        order.items.forEach { orderItem ->

            // 1. Check quantity first
            if (orderItem.quantity <= 0) {
                throw IllegalArgumentException(
                    "Order item quantity must be positive"
                )
            }

            // 2. Get stock ID
            val stockId = orderItem.stock?.stockId
                ?: throw IllegalStateException(
                    "Stock not found for order item ${orderItem.id}"
                )

            val stock = stockRepository.findByIdForUpdate(stockId)
                ?: throw IllegalStateException(
                    "Stock not found with id: $stockId"
                )

            if (orderItem.quantity <= 0) {
                throw IllegalArgumentException(
                    "Order item quantity must be positive"
                )
            }

            stock.quantity = try {
                Math.addExact(stock.quantity, orderItem.quantity)
            } catch (ex: ArithmeticException) {
                throw IllegalStateException(
                    "Stock quantity overflow for stock id: $stockId",
                    ex
                )
            }
        }
    }
}
