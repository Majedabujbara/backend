package com.university.backend.receipt

import java.math.BigDecimal
import java.time.LocalDateTime

data class ReceiptResponse(
    val receiptNumber: String,
    val orderId: Long,
    val cafeteriaName: String,
    val status: String,
    val items: List<ReceiptItemResponse>,
    val totalAmount: BigDecimal,
    val issuedAt: LocalDateTime
)