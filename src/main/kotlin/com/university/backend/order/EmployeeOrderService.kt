package com.university.backend.order

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

@Service
@Transactional(readOnly = true)
class EmployeeOrderService(
    private val orderRepository: OrderRepository
) {

    fun getEmployeeOrders(
        employeeCafeteriaId: Int,
        status: OrderStatus?
    ): List<EmployeeOrderResponse> {
        return orderRepository.findEmployeeOrders(employeeCafeteriaId.toLong(), status)
            .map { it.toEmployeeOrderResponse() }
    }

    fun getEmployeeOrderDetails(
        orderId: Long,
        employeeCafeteriaId: Int
    ): EmployeeOrderResponse {
        val order = orderRepository.findDetailsById(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        val orderCafeteriaId = order.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Order cafeteria is missing")

        if (orderCafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria order")
        }

        return order.toEmployeeOrderResponse()
    }

    private fun Order.toEmployeeOrderResponse(): EmployeeOrderResponse {
        val cafeteriaId = (this.cafeteria?.cafeteriaId ?: 0).toLong()
        val cafeteriaName = this.cafeteria?.name ?: ""
        val mappedItems = this.items.map { item ->
            val qty = item.quantity
            val subtotal = item.unitPrice.multiply(BigDecimal.valueOf(qty.toLong()))

            EmployeeOrderItemResponse(
                itemId = item.stock?.stockId?.toLong(),
                itemName = item.itemName,
                quantity = qty,
                unitPrice = item.unitPrice,
                subtotal = subtotal
            )
        }

        return EmployeeOrderResponse(
            orderId = this.id ?: 0L,
            cafeteriaId = cafeteriaId,
            cafeteriaName = cafeteriaName,
            status = this.status,
            totalAmount = this.totalPrice,
            createdAt = this.createdAt,
            items = mappedItems
        )
    }
}