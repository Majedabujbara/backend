package com.university.backend.payment

import java.math.BigDecimal
import java.time.LocalDateTime

data class ReceiptItemResponse(
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal
)

data class EmployeeReceiptResponse(
    val receiptId: Long,
    val receiptNumber: String,
    val orderId: Long,
    val cafeteriaName: String,
    val items: List<ReceiptItemResponse>,
    val totalAmount: BigDecimal,
    val paymentMethod: PaymentMethod,
    val paymentDateTime: LocalDateTime
)