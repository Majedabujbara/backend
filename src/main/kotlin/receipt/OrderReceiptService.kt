package com.university.backend.receipt

import com.university.backend.exception.OrderAccessDeniedException
import com.university.backend.exception.OrderNotCompletedException
import com.university.backend.exception.OrderNotFoundException
import com.university.backend.order.OrderRepository
import com.university.backend.order.OrderStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

@Service
class OrderReceiptService(
    private val orderRepository: OrderRepository,
    private val receiptRepository: ReceiptRepository
) {

    @Transactional
    fun getReceipt(orderId: Long, currentUserEmail: String): ReceiptResponse {
        val order = orderRepository.findById(orderId)
            .orElseThrow { OrderNotFoundException("Order with id $orderId not found") }

        val customer = order.customer
        if (customer == null || customer.email != currentUserEmail) {
            throw OrderAccessDeniedException("You are not allowed to view receipt for order $orderId")
        }

        if (order.status != OrderStatus.COMPLETED) {
            throw OrderNotCompletedException("Receipt is only available for COMPLETED orders")
        }

        val receipt = receiptRepository.findByOrderId(orderId) ?: run {
            val newReceipt = Receipt().apply {
                this.order = order
                this.receiptNumber = generateReceiptNumber(orderId)
                this.issuedAt = LocalDateTime.now()
            }
            receiptRepository.save(newReceipt)
        }

        val itemResponses = order.items.map { item ->
            val lineTotal = item.unitPrice.multiply(BigDecimal.valueOf(item.quantity.toLong()))
            ReceiptItemResponse(
                itemName = item.itemName,
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                lineTotal = lineTotal
            )
        }

        val cafeteriaName = order.cafeteria?.name ?: "Unknown Cafeteria"

        return ReceiptResponse(
            receiptNumber = receipt.receiptNumber,
            orderId = orderId,
            cafeteriaName = cafeteriaName,
            status = order.status.name,
            items = itemResponses,
            totalAmount = order.totalAmount,
            issuedAt = receipt.issuedAt
        )
    }

    private fun generateReceiptNumber(orderId: Long): String {
        val shortCode = UUID.randomUUID().toString().substring(0, 8).uppercase()
        return "RCP-$orderId-$shortCode"
    }
}