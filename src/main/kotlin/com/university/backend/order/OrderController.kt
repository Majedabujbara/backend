package com.university.backend.order

import com.university.backend.order.dto.CreateOrderRequest
import com.university.backend.order.dto.OrderResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
class OrderController(
    private val orderService: OrderService
) {

    // /api/customer/orders is the agreed route; /api/orders stays for the current frontend
    @PostMapping("/api/customer/orders", "/api/orders")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun createOrder(
        @Valid @RequestBody request: CreateOrderRequest
    ): ResponseEntity<OrderResponse> {
        val order = orderService.createOrder(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(order)
    }

    @GetMapping("/api/orders/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getMyOrders(): ResponseEntity<List<OrderResponse>> {
        val orders = orderService.getMyOrders()
        return ResponseEntity.ok(orders)
    }

    @GetMapping("/api/orders/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getOrderDetails(
        @PathVariable orderId: Long
    ): ResponseEntity<OrderResponse> {
        val order = orderService.getOrderDetails(orderId)
        return ResponseEntity.ok(order)
    }

    // POST is the agreed method; PATCH stays for the current frontend
    @RequestMapping("/api/orders/{orderId}/cancel", method = [RequestMethod.POST, RequestMethod.PATCH])
    @PreAuthorize("hasRole('CUSTOMER')")
    fun cancelOrder(
        @PathVariable orderId: Long
    ): ResponseEntity<OrderResponse> {
        val order = orderService.cancelOrder(orderId)
        return ResponseEntity.ok(order)
    }
}
