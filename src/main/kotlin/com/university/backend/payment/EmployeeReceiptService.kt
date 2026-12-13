package com.university.backend.payment

import com.university.backend.exceptions.PaymentValidationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate

@Service
class EmployeeReceiptService(
    private val receiptRepository: ReceiptRepository,
    private val paymentRepository: PaymentRepository,
    private val receiptNumberGenerator: ReceiptNumberGenerator
) {

    @Transactional(readOnly = true)
    fun getReceiptsForEmployee(
        employeeCafeteriaId: Int,
        requestedCafeteriaId: Int? = null
    ): List<EmployeeReceiptResponse> {
        if (requestedCafeteriaId != null && requestedCafeteriaId != employeeCafeteriaId) {
            throw PaymentValidationException(
                status = HttpStatus.FORBIDDEN,
                code = "FORBIDDEN_CAFETERIA_ACCESS",
                message = "Access denied for receipts outside the employee's cafeteria"
            )
        }

        val receipts = receiptRepository.findAllByCafeteriaIdOrderByIssuedAtDesc(employeeCafeteriaId)

        return receipts.mapNotNull { receipt ->
            val order = receipt.order ?: return@mapNotNull null
            val orderId = order.id ?: return@mapNotNull null
            val receiptId = receipt.id ?: return@mapNotNull null
            val payment = paymentRepository.findByReceiptId(receiptId)

            val items = order.items.map { orderItem ->
                val qty = orderItem.quantity
                val subtotal = orderItem.unitPrice.multiply(BigDecimal.valueOf(qty.toLong()))
                ReceiptItemResponse(
                    itemName = orderItem.itemName,
                    quantity = qty,
                    unitPrice = orderItem.unitPrice,
                    subtotal = subtotal
                )
            }

            EmployeeReceiptResponse(
                receiptId = receiptId,
                receiptNumber = receipt.receiptNumber,
                orderId = orderId,
                cafeteriaName = receipt.cafeteriaName,
                items = items,
                totalAmount = receipt.totalAmount,
                paymentMethod = payment?.paymentMethod ?: PaymentMethod.CASH,
                paymentDateTime = payment?.paidAt ?: receipt.issuedAt
            )
        }
    }

    fun generateNextReceiptNumber(year: Int = LocalDate.now().year): String {
        val prefix = "RCP-$year-"
        val currentCount = receiptRepository.countByReceiptNumberPrefix("$prefix%")
        return receiptNumberGenerator.generate(year = year, sequenceNumber = currentCount + 1L)
    }
}