package com.university.backend.payment.dtos

import com.university.backend.order.OrderStatus
import com.university.backend.payment.PaymentMethod
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal
import java.time.LocalDateTime

/** Body of POST /api/employee/orders/{orderId}/confirm-payment, e.g. { "paymentMethod": "VISA" }. */
data class ConfirmPaymentRequest(
    @field:NotNull(message = "Payment method is required")
    val paymentMethod: PaymentMethod?
)

data class ReceiptItemResponse(
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal
)

data class ReceiptResponse(
    val receiptId: Long,
    val receiptNumber: String,
    val orderId: Long,
    val cafeteriaName: String,
    val totalAmount: BigDecimal,
    val issuedAt: LocalDateTime,
    val items: List<ReceiptItemResponse>
)

data class PaymentResponse(
    val paymentId: Long,
    val paymentMethod: PaymentMethod,
    val amount: BigDecimal,
    val paidAt: LocalDateTime,
    val confirmedByEmployeeId: Long,
    val confirmedByEmployeeName: String
)

data class ConfirmPaymentResponse(
    val orderId: Long,
    val orderStatus: OrderStatus,
    val receipt: ReceiptResponse,
    val payment: PaymentResponse
)
