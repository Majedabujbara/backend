package com.university.backend.payment.dto

import com.university.backend.payment.PaymentMethod
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal

data class PaymentRequest(
    @field:NotNull
    val receiptId: Long?,

    @field:NotNull
    val paymentMethod: PaymentMethod?,

    @field:NotNull
    @field:DecimalMin("0.01")
    val amount: BigDecimal?
)