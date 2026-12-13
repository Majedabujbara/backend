package com.university.backend.order


import com.university.backend.payment.dtos.ConfirmPaymentResponse
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/orders")
class EmployeeOrderController(
    private val employeeOrderService: EmployeeOrderService
) {

    @GetMapping
    fun getOrders(
        @RequestParam(required = false) status: OrderStatus?,
        @RequestParam cafeteriaId: Long
    ): ResponseEntity<List<EmployeeOrderResponse>> {
        val orders = employeeOrderService.getEmployeeOrders(
            employeeCafeteriaId = cafeteriaId.toInt(),
            status = status
        )
        return ResponseEntity.ok(orders)
    }

    @GetMapping("/{orderId}")
    fun getOrderDetails(
        @PathVariable orderId: Long,
        @RequestParam cafeteriaId: Long
    ): ResponseEntity<EmployeeOrderResponse> {
        val details = employeeOrderService.getEmployeeOrderDetails(
            orderId = orderId,
            employeeCafeteriaId = cafeteriaId.toInt()
        )
        return ResponseEntity.ok(details)
    }

    @PatchMapping("/{orderId}/cancel")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun cancelOrder(@PathVariable orderId: Long): ResponseEntity<EmployeeOrderResponse> {
        val cancelledOrder = employeeOrderService.cancelOrder(orderId)
        return ResponseEntity.ok(cancelledOrder)
    }

    @PostMapping("/{orderId}/confirm-payment")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun confirmPayment(@PathVariable orderId: Long): ResponseEntity<ConfirmPaymentResponse> {
        val result = employeeOrderService.confirmPayment(orderId)
        return ResponseEntity.status(HttpStatus.CREATED).body(result)
    }
}