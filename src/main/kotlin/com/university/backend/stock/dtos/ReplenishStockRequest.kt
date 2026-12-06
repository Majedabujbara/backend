package com.university.backend.stock.dtos

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

data class ReplenishStockRequest(
    @field:NotNull(message = "Quantity is required")
    @field:Min(value = 1, message = "Added quantity must be a positive integer")
    val quantity: Int?
)
