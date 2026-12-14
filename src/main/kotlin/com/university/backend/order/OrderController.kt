package com.university.backend.order

import com.university.backend.order.dto.CreateOrderRequest
import com.university.backend.order.dto.OrderResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/orders")
class OrderController(
    private val orderService: OrderService
) {

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    fun createOrder(
        @Valid @RequestBody request: CreateOrderRequest
    ): ResponseEntity<OrderResponse> {
        val order = orderService.createOrder(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(order)
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getMyOrders(): ResponseEntity<List<OrderResponse>> {
        val orders = orderService.getMyOrders()
        return ResponseEntity.ok(orders)
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getOrderDetails(
        @PathVariable orderId: Long
    ): ResponseEntity<OrderResponse> {
        val order = orderService.getOrderDetails(orderId)
        return ResponseEntity.ok(order)
    }

    @PatchMapping("/{orderId}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun cancelOrder(
        @PathVariable orderId: Long
    ): ResponseEntity<OrderResponse> {
        val order = orderService.cancelOrder(orderId)
        return ResponseEntity.ok(order)
    }
}
