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

        // Lock each stock row first (SELECT ... FOR UPDATE) and only then read its quantity.
        // Nothing is loaded without a lock beforehand, so the quantity seen here is always
        // the current one and two orders cannot sell the same units.
        // Rows are locked in item-id order so concurrent orders never deadlock.
        val lockedStocks = linkedMapOf<Int, Stock>()

        for (itemId in requestedItems.keys.sorted()) {

            val stock = stockRepository.findByCafeteriaAndItemForUpdate(cafeteriaId, itemId)
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active stock not found for item $itemId"
                )

            // Reject inactive stock. An item deleted from the catalog can still be ordered
            // until its remaining stock runs out; it just can't be restocked.
            if (!stock.active || stock.item == null) {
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
                    "Not enough quantity of ${stock.item?.name ?: "item $itemId"}"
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
