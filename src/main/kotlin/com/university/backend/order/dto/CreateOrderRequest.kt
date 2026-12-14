package com.university.backend.order.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive

data class CreateOrderRequest(

    @field:NotNull
    @field:Positive
    val cafeteriaId: Int,

    @field:NotEmpty
    @field:Valid
    val items: List<CreateOrderItemRequest>
)

data class CreateOrderItemRequest(

    @field:NotNull
    @field:Positive
    val itemId: Int,

    @field:NotNull
    @field:Positive
    val quantity: Int
)
