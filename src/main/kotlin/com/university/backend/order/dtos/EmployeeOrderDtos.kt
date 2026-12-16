package com.university.backend.order

import java.math.BigDecimal
import java.time.LocalDateTime

data class EmployeeOrderItemResponse(
    val itemId: Long?,
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal
)

data class EmployeeOrderResponse(
    val orderId: Long,
    val cafeteriaId: Long,
    val cafeteriaName: String,
    val status: OrderStatus,
    val totalAmount: BigDecimal,
    val createdAt: LocalDateTime,
    val items: List<EmployeeOrderItemResponse>
)