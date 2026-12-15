package com.university.backend.order.dto

import java.math.BigDecimal
import java.time.LocalDateTime

data class OrderReceiptItemResponse(
    val itemId: Long,
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal
)

data class OrderReceiptResponse(
    val receiptId: Long,
    val receiptNumber: String,
    val orderId: Long,
    val cafeteriaName: String,
    val items: List<OrderReceiptItemResponse>,
    val totalAmount: BigDecimal,
    val paymentMethod: String,
    val paymentDateTime: LocalDateTime?
)