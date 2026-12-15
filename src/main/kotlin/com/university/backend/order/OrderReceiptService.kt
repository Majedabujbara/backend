package com.university.backend.order

import com.university.backend.exceptions.ReceiptOrderAccessDeniedException
import com.university.backend.exceptions.ReceiptOrderNotCompletedException
import com.university.backend.exceptions.ReceiptOrderNotFoundException
import com.university.backend.order.dto.OrderReceiptItemResponse
import com.university.backend.order.dto.OrderReceiptResponse
import com.university.backend.security.CurrentUserProvider
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
@Transactional(readOnly = true)
class OrderReceiptService(
    private val orderRepository: OrderRepository,
    private val currentUserProvider: CurrentUserProvider
) {

    fun getOrderReceipt(orderId: Long): OrderReceiptResponse {
        val currentUserId = currentUserProvider.userId

        val order = orderRepository.findById(orderId)
            .orElseThrow { ReceiptOrderNotFoundException("Order not found: $orderId") }

        if (order.customer?.id != currentUserId) {
            throw ReceiptOrderAccessDeniedException("Access denied for order: $orderId")
        }

        if (order.status != OrderStatus.COMPLETED) {
            throw ReceiptOrderNotCompletedException("Order is not completed: $orderId")
        }

        val resolvedOrderId = requireNotNull(order.id) { "Order id must not be null" }

        val items = order.items.map { item ->
            val resolvedItemId = requireNotNull(item.id) { "OrderItem id must not be null" }
            val unitPrice = item.unitPrice
            val quantity = item.quantity
            OrderReceiptItemResponse(
                itemId = resolvedItemId,
                itemName = item.itemName,
                quantity = quantity,
                unitPrice = unitPrice,
                subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity.toLong()))
            )
        }

        return OrderReceiptResponse(
            receiptId = resolvedOrderId,
            receiptNumber = "RCP-$resolvedOrderId",
            orderId = resolvedOrderId,
            cafeteriaName = order.cafeteria?.name.orEmpty(),
            items = items,
            totalAmount = order.totalPrice,
            paymentMethod = "N/A",
            paymentDateTime = order.updatedAt
        )
    }
}