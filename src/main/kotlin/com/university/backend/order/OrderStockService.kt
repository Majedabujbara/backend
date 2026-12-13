package com.university.backend.order

    import com.university.backend.stock.Stock
    import com.university.backend.stock.StockRepository
    import org.springframework.http.HttpStatus
    import org.springframework.stereotype.Service
    import org.springframework.transaction.annotation.Propagation
    import org.springframework.transaction.annotation.Transactional
    import org.springframework.web.server.ResponseStatusException

    @Service
    class OrderStockService(
        private val stockRepository: StockRepository
    ) {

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
                    "Requested quantity must be greater than zero"
                )
            }

            val lockedStocks = linkedMapOf<Int, Stock>()

            for ((itemId, quantity) in requestedItems.toSortedMap()) {

                val stock = stockRepository
                    .findByCafeteriaAndItemForUpdate(
                        cafeteriaId,
                        itemId
                    )
                    ?: throw ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock record not found for item $itemId"
                    )

                if (!stock.active) {
                    throw ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Stock is not available"
                    )
                }

                if (stock.quantity < quantity) {
                    throw ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Requested quantity is not available"
                    )
                }

                lockedStocks[itemId] = stock
            }

            for ((itemId, stock) in lockedStocks) {
                stock.quantity -= requestedItems.getValue(itemId)
            }

            return lockedStocks
        }
    }
