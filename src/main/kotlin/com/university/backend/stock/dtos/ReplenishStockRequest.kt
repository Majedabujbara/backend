
package com.university.backend.stock.dtos

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

data class ReplenishStockRequest(
    @field:NotNull(message = "Quantity to add is required")
    @field:Min(value = 1, message = "Quantity to add must be greater than zero")
    val quantityToAdd: Int?
)
