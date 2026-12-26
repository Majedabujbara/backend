package com.university.backend.payment

import com.university.backend.payment.dtos.CustomerReceiptResponse
import com.university.backend.payment.dtos.ReceiptItemResponse
import com.university.backend.security.CurrentUserProvider
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

@Service
@Transactional(readOnly = true)
class CustomerReceiptService(
    private val paymentRepository: PaymentRepository,
    private val currentUserProvider: CurrentUserProvider
) {

    // The customer id always comes from the logged-in token, never from the request,
    // so a customer can only ever read their own receipts.
    fun getMyReceipts(): List<CustomerReceiptResponse> =
        paymentRepository.findAllWithReceiptAndItemsByCustomerId(currentUserProvider.userId)
            .mapNotNull { it.toCustomerReceiptResponse() }

    // Another customer's receipt is not found by the query, so it returns 404
    // (the same rule as customer orders, and it does not reveal that the receipt exists).
    fun getMyReceipt(receiptId: Long): CustomerReceiptResponse =
        paymentRepository.findByReceiptIdAndCustomerId(receiptId, currentUserProvider.userId)
            ?.toCustomerReceiptResponse()
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Receipt not found")

    private fun Payment.toCustomerReceiptResponse(): CustomerReceiptResponse? {
        val receipt = receipt ?: return null
        val order = receipt.order ?: return null

        return CustomerReceiptResponse(
            receiptId = receipt.id ?: 0L,
            receiptNumber = receipt.receiptNumber,
            orderId = order.id ?: 0L,
            cafeteriaName = receipt.cafeteriaName,
            items = order.items.map { item ->
                ReceiptItemResponse(
                    itemName = item.itemName,
                    quantity = item.quantity,
                    unitPrice = item.unitPrice,
                    subtotal = item.unitPrice.multiply(BigDecimal.valueOf(item.quantity.toLong())),
                    removedIngredients = item.removedIngredientNames()
                )
            },
            totalAmount = receipt.totalAmount,
            paymentMethod = paymentMethod,
            paymentDateTime = paidAt
        )
    }
}
