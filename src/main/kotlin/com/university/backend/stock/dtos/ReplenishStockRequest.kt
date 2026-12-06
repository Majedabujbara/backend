package com.university.backend.stock.dtos

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive

data class ReplenishStockRequest(
    @field:NotNull(message = "Quantity to add is required")
    @field:Positive(message = "Quantity to add must be greater than zero")
    val quantityToAdd: Int? = null
)