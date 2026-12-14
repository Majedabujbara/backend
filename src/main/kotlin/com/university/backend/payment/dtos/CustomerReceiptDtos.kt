package com.university.backend.payment.dtos

import com.university.backend.payment.PaymentMethod
import java.math.BigDecimal
import java.time.LocalDateTime

data class CustomerReceiptResponse(
    val receiptId: Long,
    val receiptNumber: String,
    val orderId: Long,
    val cafeteriaName: String,
    val items: List<ReceiptItemResponse>,
    val totalAmount: BigDecimal,
    val paymentMethod: PaymentMethod,
    val paymentDateTime: LocalDateTime
)
