package com.university.backend.stock.dtos

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

data class AddStockRequest(
    @field:NotNull(message = "Item ID is required")
    @field:Min(value = 1, message = "Item ID must be a positive integer")
    val itemId: Int?,

    @field:NotNull(message = "Initial quantity is required")
    @field:Min(value = 1, message = "Initial quantity must be greater than zero")
    val initialQuantity: Int?
)