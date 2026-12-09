package com.university.backend.stock.dtos

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import tools.jackson.databind.annotation.JsonDeserialize

data class AddStockRequest(
    @field:NotNull(message = "Catalog item ID is required")
    @field:Min(value = 1, message = "Catalog item ID must be a positive integer")
    val catalogItemId: Int?,

    @field:NotNull(message = "Initial quantity is required")
    @field:Min(value = 1, message = "Initial quantity must be at least 1")
    @field:Max(value = 10000, message = "Initial quantity must not exceed 10000")
    @param:JsonDeserialize(using = StockQuantityDeserializer::class)
    val initialQuantity: Int?
)
