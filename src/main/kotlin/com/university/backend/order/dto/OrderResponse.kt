package com.university.backend.order.dto

import com.university.backend.order.OrderStatus
import java.math.BigDecimal
import java.time.LocalDateTime

data class OrderResponse(
    val orderId: Long,
    val cafeteriaId: Int,
    val cafeteriaName: String,
    val status: OrderStatus,
    val totalAmount: BigDecimal,
    val createdAt: LocalDateTime,
    val items: List<OrderItemResponse>
)

data class OrderItemResponse(
    val itemId: Int,
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal,
    val removedIngredients: List<RemovedIngredientResponse> = emptyList()
)

data class RemovedIngredientResponse(
    val ingredientId: Int?,
    val name: String
)