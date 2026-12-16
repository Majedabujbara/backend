package com.university.backend.exceptions

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

/** Not enough stock for an order. Names the item when it is known, e.g. "Not enough quantity of Lemon Juice". */
class InsufficientStockException(itemName: String? = null) :
    ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        if (itemName != null) "Not enough quantity of $itemName" else "Requested quantity is not available"
    )
