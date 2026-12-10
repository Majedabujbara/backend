package com.university.backend.stock.dtos

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import tools.jackson.databind.annotation.JsonDeserialize

data class ReplenishStockRequest(
    @field:NotNull(message = "Quantity is required")
    @field:Min(value = 1, message = "Added quantity must be a positive integer")
    @field:Max(value = 10000, message = "Quantity must not exceed 10000")
    @param:JsonDeserialize(using = StockQuantityDeserializer::class)
    val quantity: Int? = null
)
