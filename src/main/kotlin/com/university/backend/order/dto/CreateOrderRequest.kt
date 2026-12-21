package com.university.backend.order.dto

import com.university.backend.stock.dtos.StockQuantityDeserializer
import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import tools.jackson.databind.annotation.JsonDeserialize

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
    // Only real JSON integers are accepted: 1.5 or "2" are rejected with 400 instead of being truncated
    @param:JsonDeserialize(using = StockQuantityDeserializer::class)
    val quantity: Int,

    val removedIngredientIds: List<Int> = emptyList()
)
