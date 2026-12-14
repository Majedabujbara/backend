
package com.university.backend.order

import com.university.backend.stock.Stock
import com.university.backend.stock.StockRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

@Service
class CustomerOrderStockService(
    private val stockRepository: StockRepository
) {

    // Deduct stock quantities when creating a customer order
    @Transactional(propagation = Propagation.MANDATORY)
    fun deductStock(
        cafeteriaId: Int,
        requestedItems: Map<Int, Int>
    ): Map<Int, Stock> {

        if (requestedItems.isEmpty()) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Order must contain at least one item"
            )
        }

        if (requestedItems.values.any { it <= 0 }) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Item quantities must be greater than zero"
            )
        }

        // Get active stock records for the selected cafeteria
        val availableStocks =
            stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(cafeteriaId)

        // Map item IDs to their stock IDs
        val stockIdsByItemId = availableStocks.mapNotNull { stock ->
            val itemId = stock.item?.itemId
            val stockId = stock.stockId

            if (itemId != null && stockId != null) {
                itemId to stockId
            } else {
                null
            }
        }.toMap()

        // Find the stock record for every requested item
        val requestedStockIds = requestedItems.keys.map { itemId ->

            val stockId = stockIdsByItemId[itemId]
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active stock not found for item $itemId"
                )

            itemId to stockId
        }.sortedBy { it.second }

        // Lock stock records in a consistent order
        val lockedStocks = linkedMapOf<Int, Stock>()

        for ((itemId, stockId) in requestedStockIds) {

            val stock = stockRepository.findByIdForUpdate(stockId)
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock record not found"
                )

            if (
                !stock.active ||
                stock.cafeteria?.cafeteriaId != cafeteriaId ||
                stock.item?.itemId != itemId
            ) {
                throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Requested item is not available in this cafeteria"
                )
            }

            lockedStocks[itemId] = stock
        }

        // Validate all quantities before deducting stock
        for ((itemId, quantity) in requestedItems) {

            val stock = lockedStocks.getValue(itemId)

            if (stock.quantity < quantity) {
                throw ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock for item $itemId"
                )
            }
        }

        // Deduct the requested quantities
        for ((itemId, quantity) in requestedItems) {
            lockedStocks.getValue(itemId).quantity -= quantity
        }

        return lockedStocks
    }
}
