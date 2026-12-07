package com.university.backend.stock.dtos

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

data class ReplenishStockRequest(
    @field:NotNull(message = "Quantity to add is required")
    @field:Min(value = 1, message = "Quantity to add must be at least 1")
    @field:Max(value = 10000, message = "Quantity to add must not exceed 10000")
    val quantityToAdd: Int?
)