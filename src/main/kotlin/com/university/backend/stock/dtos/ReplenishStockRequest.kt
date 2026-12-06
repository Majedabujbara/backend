package com.university.backend.stock.dtos

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

data class ReplenishStockRequest(

    @field:NotNull(message = "Added quantity is required")
    @field:Min(value = 1, message = "Added quantity must be greater than zero")
    val addedQuantity: Int?
)