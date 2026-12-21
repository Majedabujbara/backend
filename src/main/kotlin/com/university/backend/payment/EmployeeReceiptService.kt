package com.university.backend.payment

import com.university.backend.payment.dtos.EmployeeReceiptResponse
import com.university.backend.payment.dtos.ReceiptItemResponse
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
@Transactional(readOnly = true)
class EmployeeReceiptService(
    private val paymentRepository: PaymentRepository
) {

    /**
     * Returns the cafeteria's receipts, newest first. Everything is loaded by one
     * JOIN FETCH query, so no repository call happens inside the loop.
     */
    fun getReceiptsForEmployee(cafeteriaId: Int): List<EmployeeReceiptResponse> =
        paymentRepository.findAllWithReceiptAndItemsByCafeteriaId(cafeteriaId).mapNotNull { payment ->
            val receipt = payment.receipt ?: return@mapNotNull null
            val order = receipt.order ?: return@mapNotNull null

            EmployeeReceiptResponse(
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
                paymentMethod = payment.paymentMethod,
                paymentDateTime = payment.paidAt
            )
        }
}
