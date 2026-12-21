package com.university.backend.payment.dtos

import com.university.backend.order.OrderStatus
import com.university.backend.payment.PaymentMethod
import java.math.BigDecimal
import java.time.LocalDateTime
import com.university.backend.order.dto.RemovedIngredientResponse

data class ReceiptItemResponse(
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal,
    val removedIngredients: List<RemovedIngredientResponse> = emptyList()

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
