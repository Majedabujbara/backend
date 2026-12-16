package com.university.backend.order

import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.order.dto.CreateOrderRequest
import com.university.backend.order.dto.OrderResponse
import com.university.backend.order.dto.OrderItemResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

@Service
class OrderService(
    private val orderRepository: OrderRepository,
    private val orderStockService: OrderStockService,
    private val cafeteriaRepository: CafeteriaRepository,
    private val personRepository: PersonRepository,
    private val currentUserProvider: CurrentUserProvider,
    private val orderCancellationService: OrderCancellationService
) {

    // Create a new order
    @Transactional
    fun createOrder(request: CreateOrderRequest): OrderResponse {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can create orders"
            )
        }

        val customer = personRepository
            .findByIdAndDeletedAtIsNull(currentUserProvider.userId)
            .orElseThrow {
                ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found"
                )
            }

        val cafeteria = cafeteriaRepository
            .findByCafeteriaIdAndDeletedAtIsNull(request.cafeteriaId)
            .orElseThrow {
                ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cafeteria not found"
                )
            }

        val requestedItems = request.items
            .groupBy { it.itemId }
            .mapValues { (_, items) ->
                items.sumOf { it.quantity }
            }

        val lockedStocks = orderStockService.deductStock(
            request.cafeteriaId,
            requestedItems
        )

        val order = Order().apply {
            this.customer = customer
            this.cafeteria = cafeteria
            this.status = OrderStatus.PENDING
        }

        var totalPrice = BigDecimal.ZERO

        for ((itemId, quantity) in requestedItems) {

            val stock = lockedStocks[itemId]
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock not found for item $itemId"
                )

            val item = stock.item
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Item not found"
                )

            val unitPrice = item.price

            val subtotal = unitPrice.multiply(
                BigDecimal.valueOf(quantity.toLong())
            )

            totalPrice = totalPrice.add(subtotal)

            val orderItem = OrderItem().apply {
                this.order = order
                this.stock = stock
                this.itemName = item.name
                this.unitPrice = unitPrice
                this.quantity = quantity
            }

            order.items.add(orderItem)
        }

        order.totalPrice = totalPrice

        val savedOrder = orderRepository.save(order)

        return toOrderResponse(savedOrder)
    }

    // Get all orders belonging to the logged-in customer
    @Transactional(readOnly = true)
    fun getMyOrders(): List<OrderResponse> {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can view their orders"
            )
        }

        val customerId = currentUserProvider.userId

        val orders = orderRepository
            .findAllByCustomer_IdOrderByCreatedAtDesc(customerId)

        return orders.map { order ->
            toOrderResponse(order)
        }
    }

    // Get details of one order belonging to the logged-in customer
    @Transactional(readOnly = true)
    fun getOrderDetails(orderId: Long): OrderResponse {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can view order details"
            )
        }

        val customerId = currentUserProvider.userId

        val order = orderRepository
            .findByIdAndCustomer_Id(orderId, customerId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            )

        return toOrderResponse(order)
    }

    // Cancel a pending order and restore its stock
    @Transactional
    fun cancelOrder(orderId: Long): OrderResponse {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can cancel orders"
            )
        }

        val customerId = currentUserProvider.userId

        // Customers can only cancel their own orders.
        // Lock the row while checking ownership, so the status checked next is the
        // current one and an order accepted a moment ago can't be cancelled.
        orderRepository.findByIdAndCustomer_IdForUpdate(orderId, customerId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            )

        // Same cancel logic as the employee endpoint: locks the order, allows PENDING
        // only (409 otherwise), sets CANCELLED and restores the stock.
        val order = orderCancellationService.cancelOrder(orderId)

        return toOrderResponse(order)
    }

    // Convert Order entity to OrderResponse DTO
    private fun toOrderResponse(order: Order): OrderResponse {

        val cafeteria = order.cafeteria
            ?: throw IllegalStateException("Order cafeteria is missing")

        return OrderResponse(
            orderId = order.id
                ?: throw IllegalStateException("Order ID is missing"),

            cafeteriaId = cafeteria.cafeteriaId
                ?: throw IllegalStateException("Cafeteria ID is missing"),

            cafeteriaName = cafeteria.name,
            status = order.status,
            totalAmount = order.totalPrice,
            createdAt = order.createdAt,

            items = order.items.map { orderItem ->

                val item = orderItem.stock?.item
                    ?: throw IllegalStateException("Order item is missing")

                OrderItemResponse(
                    itemId = item.itemId
                        ?: throw IllegalStateException("Item ID is missing"),
                    itemName = orderItem.itemName,
                    quantity = orderItem.quantity,
                    unitPrice = orderItem.unitPrice,
                    subtotal = orderItem.unitPrice.multiply(
                        BigDecimal.valueOf(orderItem.quantity.toLong())
                    )
                )
            }
        )
    }
}
