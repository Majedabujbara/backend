package com.university.backend.stock

import com.university.backend.order.Order
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

// Same limit as the stock table's chk_stock_quantity_range and StockService
private const val MAX_STOCK_QUANTITY = 10000

@Service
class StockRestorationService(
    private val stockRepository: StockRepository
) {

    @Transactional
    fun restoreOrderStock(order: Order) {

        // Recipe-based lines never took finished stock. Same lock order as OrderStockService.
        val finishedItems = order.items
            .filter { !it.recipeBased }
            .sortedBy { it.stock?.item?.itemId ?: 0 }

        finishedItems.forEach { orderItem ->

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

            val restoredQuantity = try {
                Math.addExact(stock.quantity, orderItem.quantity)
            } catch (ex: ArithmeticException) {
                throw IllegalStateException(
                    "Stock quantity overflow for stock id: $stockId",
                    ex
                )
            }

            // Refuse the cancel with a clear 409 instead of letting the database's
            // chk_stock_quantity_range reject it with a generic error. The exception
            // rolls back the whole cancellation, so the order stays PENDING.
            if (restoredQuantity > MAX_STOCK_QUANTITY) {
                throw ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot cancel: restoring stock would exceed the maximum of $MAX_STOCK_QUANTITY"
                )
            }

            stock.quantity = restoredQuantity
        }
    }
}
