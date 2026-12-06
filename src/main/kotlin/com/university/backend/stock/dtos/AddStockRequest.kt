package com.university.backend.stock.dtos

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

data class AddStockRequest(
    @field:NotNull(message = "Catalog item ID is required")
    @field:Min(value = 1, message = "Catalog item ID must be a positive integer")
    val catalogItemId: Int?,


    @field:NotNull(message = "Initial quantity is required")
    @field:Min(value = 1, message = "Initial quantity must be greater than zero")
    val initialQuantity: Int?
)