package com.university.backend.item.dto

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal

data class CreateItemRequest(
    @field:NotBlank(message = "Item name cannot be empty")
    @field:Size(min = 2, max = 120, message = "Item name must be between 2 and 120 characters")
    val name: String,

    @field:NotNull(message = "Item price is required")
    @field:DecimalMin(value = "0.01", inclusive = true, message = "Price must be greater than zero")
    @field:Digits(integer = 8, fraction = 2, message = "Price must have up to 8 integer digits and 2 decimal places")
    val price: BigDecimal
)