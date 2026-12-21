package com.university.backend.order.dtos

import java.math.BigDecimal
import java.time.LocalDateTime
import com.university.backend.order.OrderStatus
import com.university.backend.order.dto.RemovedIngredientResponse

data class EmployeeOrderItemResponse(
    val itemId: Int?,
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal,
    val removedIngredients: List<RemovedIngredientResponse> = emptyList()

)

data class EmployeeOrderResponse(
    val orderId: Long,
    val cafeteriaId: Int,
    val cafeteriaName: String,
    val status: OrderStatus,
    val totalAmount: BigDecimal,
    val createdAt: LocalDateTime,
    val items: List<EmployeeOrderItemResponse>
)