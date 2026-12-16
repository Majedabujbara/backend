package com.university.backend.order

import com.university.backend.payment.dtos.ConfirmPaymentRequest
import com.university.backend.payment.dtos.ConfirmPaymentResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/orders")
@PreAuthorize("hasRole('EMPLOYEE')")
class EmployeeOrderController(
    private val employeeOrderService: EmployeeOrderService
) {

    @GetMapping
    fun getOrders(
        @RequestParam(required = false) status: OrderStatus?,
        @RequestParam(required = false) cafeteriaId: Long?
    ): ResponseEntity<List<EmployeeOrderResponse>> {
        val orders = employeeOrderService.getEmployeeOrders(
            employeeCafeteriaId = cafeteriaId?.toInt() ?: 0,
            status = status
        )
        return ResponseEntity.ok(orders)
    }

    @GetMapping("/{orderId}")
    fun getOrderDetails(
        @PathVariable orderId: Long,
        @RequestParam(required = false) cafeteriaId: Long?
    ): ResponseEntity<EmployeeOrderResponse> {
        val details = employeeOrderService.getEmployeeOrderDetails(
            orderId = orderId,
            employeeCafeteriaId = cafeteriaId?.toInt() ?: 0
        )
        return ResponseEntity.ok(details)
    }

    @PatchMapping("/{orderId}/accept")
    fun acceptOrder(@PathVariable orderId: Long): ResponseEntity<EmployeeOrderResponse> {
        val acceptedOrder = employeeOrderService.acceptOrder(orderId)
        return ResponseEntity.ok(acceptedOrder)
    }

    @PatchMapping("/{orderId}/cancel")
    fun cancelOrder(@PathVariable orderId: Long): ResponseEntity<EmployeeOrderResponse> {
        val cancelledOrder = employeeOrderService.cancelOrder(orderId)
        return ResponseEntity.ok(cancelledOrder)
    }

    @PostMapping("/{orderId}/confirm-payment")
    fun confirmPayment(
        @PathVariable orderId: Long,
        @Valid @RequestBody request: ConfirmPaymentRequest
    ): ResponseEntity<ConfirmPaymentResponse> {
        // @Valid has already rejected a missing method, so it is not null here.
        val result = employeeOrderService.confirmPayment(orderId, request.paymentMethod!!)
        return ResponseEntity.status(HttpStatus.CREATED).body(result)
    }
}