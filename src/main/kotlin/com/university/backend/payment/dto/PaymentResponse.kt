package com.university.backend.payment.dto

import com.university.backend.payment.PaymentMethod
import java.math.BigDecimal
import java.time.LocalDateTime

data class PaymentResponse(
    val paymentId: Long,
    val receiptId: Long,
    val paymentMethod: PaymentMethod,
    val amount: BigDecimal,
    val paidAt: LocalDateTime
)