package com.university.backend.payment

import com.university.backend.exceptions.PaymentValidationException
import com.university.backend.order.Order
import com.university.backend.order.OrderStatus
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import java.math.BigDecimal

@Component
class PaymentValidationService {

    fun validate(
        paymentMethod: PaymentMethod?,
        order: Order?,
        employeeCafeteriaId: Long?,
        paidAmount: BigDecimal?
    ): Order {
        if (paymentMethod != PaymentMethod.CASH) {
            throw PaymentValidationException(
                status = HttpStatus.BAD_REQUEST,
                code = "INVALID_PAYMENT_METHOD",
                message = "Only CASH payment method is supported"
            )
        }

        val targetOrder = order ?: throw PaymentValidationException(
            status = HttpStatus.NOT_FOUND,
            code = "ORDER_NOT_FOUND",
            message = "Order not found"
        )

        val orderCafeteriaId = targetOrder.cafeteria?.cafeteriaId?.toLong()
        if (employeeCafeteriaId == null || orderCafeteriaId == null || employeeCafeteriaId != orderCafeteriaId) {
            throw PaymentValidationException(
                status = HttpStatus.FORBIDDEN,
                code = "FORBIDDEN_CAFETERIA_ACCESS",
                message = "Access denied for orders outside the employee's cafeteria"
            )
        }

        if (targetOrder.status != OrderStatus.ACCEPTED) {
            throw PaymentValidationException(
                status = HttpStatus.CONFLICT,
                code = "INVALID_ORDER_STATUS",
                message = "Order must be ACCEPTED before confirming payment"
            )
        }

        if (paidAmount == null || paidAmount.compareTo(targetOrder.totalPrice) != 0) {
            throw PaymentValidationException(
                status = HttpStatus.BAD_REQUEST,
                code = "PAYMENT_AMOUNT_MISMATCH",
                message = "Payment amount must match the original order total"
            )
        }

        return targetOrder
    }
}