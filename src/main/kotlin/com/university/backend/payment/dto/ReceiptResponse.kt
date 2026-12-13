package com.university.backend.payment.dto

import java.math.BigDecimal
import java.time.LocalDateTime

data class ReceiptResponse(
    val receiptId: Long,
    val receiptNumber: String,
    val orderId: Long,
    val cafeteriaName: String,
    val totalAmount: BigDecimal,
    val issuedAt: LocalDateTime
)