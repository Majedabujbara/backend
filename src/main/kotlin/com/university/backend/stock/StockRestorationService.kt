package com.university.backend.stock

import com.university.backend.order.Order
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Keep capacity enforcement on employee stock pulling/stock service;
// order cancellation should not fail when stock is already full.
private const val MAX_STOCK_QUANTITY = 10000

@Service
class StockRestorationService(
    private val stockRepository: StockRepository
) {

    @Transactional
    fun restoreOrderStock(order: Order) {

        order.items.forEach { orderItem ->

            if (orderItem.quantity <= 0) {
                throw IllegalArgumentException(
                    "Order item quantity must be positive"
                )
            }

            val stockId = orderItem.stock?.stockId
                ?: throw IllegalStateException(
                    "Stock not found for order item ${orderItem.id}"
                )

            val stock = stockRepository.findByIdForUpdate(stockId)
                ?: throw IllegalStateException(
                    "Stock not found with id: $stockId"
                )

            val restoredQuantity = try {
                Math.addExact(stock.quantity, orderItem.quantity)
            } catch (_: ArithmeticException) {
                MAX_STOCK_QUANTITY
            }

            stock.quantity = restoredQuantity.coerceAtMost(MAX_STOCK_QUANTITY)
        }
    }
}