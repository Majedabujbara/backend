package com.university.backend.item

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import java.math.BigDecimal

data class UpdateItemRequest(

    @field:NotBlank(message = "Name cannot be empty")
    val name: String,

    @field:DecimalMin("0.01", message = "Price must be greater than zero")
    @field:Digits(integer = 8, fraction = 2)
    val price: BigDecimal
)