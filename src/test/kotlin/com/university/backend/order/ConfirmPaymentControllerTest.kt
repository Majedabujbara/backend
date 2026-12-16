package com.university.backend.order

import com.university.backend.exceptions.GlobalExceptionHandler
import com.university.backend.payment.PaymentMethod
import com.university.backend.payment.dtos.ConfirmPaymentResponse
import com.university.backend.payment.dtos.PaymentResponse
import com.university.backend.payment.dtos.ReceiptResponse
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal
import java.time.LocalDateTime

/** POST /api/employee/orders/{id}/confirm-payment saves the method the employee chose, and only CASH or VISA. */
class ConfirmPaymentControllerTest {

    private val service = mock(EmployeeOrderService::class.java)
    private val mvc: MockMvc = MockMvcBuilders
        .standaloneSetup(EmployeeOrderController(service))
        .setControllerAdvice(GlobalExceptionHandler())
        .build()

    private fun paid(method: PaymentMethod) = ConfirmPaymentResponse(
        orderId = 5,
        orderStatus = OrderStatus.COMPLETED,
        receipt = ReceiptResponse(
            receiptId = 1, receiptNumber = "RCP-1", orderId = 5, cafeteriaName = "Cafe",
            totalAmount = BigDecimal("2.50"), issuedAt = LocalDateTime.now(), items = emptyList()
        ),
        payment = PaymentResponse(
            paymentId = 1, paymentMethod = method, amount = BigDecimal("2.50"),
            paidAt = LocalDateTime.now(), confirmedByEmployeeId = 3, confirmedByEmployeeName = "Sami"
        )
    )

    private fun confirm(body: String?) = mvc.perform(
        post("/api/employee/orders/5/confirm-payment").contentType(MediaType.APPLICATION_JSON)
            .let { if (body != null) it.content(body) else it }
    )

    @Test
    fun `cash payment is saved as cash`() {
        `when`(service.confirmPayment(5L, PaymentMethod.CASH)).thenReturn(paid(PaymentMethod.CASH))

        confirm("""{"paymentMethod":"CASH"}""")
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.payment.paymentMethod").value("CASH"))
        verify(service).confirmPayment(5L, PaymentMethod.CASH)
    }

    @Test
    fun `visa payment is saved as visa`() {
        `when`(service.confirmPayment(5L, PaymentMethod.VISA)).thenReturn(paid(PaymentMethod.VISA))

        confirm("""{"paymentMethod":"VISA"}""")
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.payment.paymentMethod").value("VISA"))
        verify(service).confirmPayment(5L, PaymentMethod.VISA)
    }

    @Test
    fun `missing payment method returns 400`() {
        confirm("{}").andExpect(status().isBadRequest)
        verify(service, never()).confirmPayment(anyLong(), anyPaymentMethod())
    }

    @Test
    fun `unknown payment method returns 400`() {
        confirm("""{"paymentMethod":"BITCOIN"}""").andExpect(status().isBadRequest)
        verify(service, never()).confirmPayment(anyLong(), anyPaymentMethod())
    }

    @Test
    fun `missing body returns 400`() {
        confirm(null).andExpect(status().isBadRequest)
        verify(service, never()).confirmPayment(anyLong(), anyPaymentMethod())
    }

    // Mockito's any() returns null, which Kotlin rejects for a non-null parameter.
    private fun anyPaymentMethod(): PaymentMethod {
        org.mockito.ArgumentMatchers.any(PaymentMethod::class.java)
        return PaymentMethod.CASH
    }
}
