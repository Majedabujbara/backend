package com.university.backend.order

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/orders")
class EmployeeOrderController(
    private val employeeOrderService: EmployeeOrderService
) {

    @GetMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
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
    @PreAuthorize("hasRole('EMPLOYEE')")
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
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun acceptOrder(@PathVariable orderId: Long): ResponseEntity<EmployeeOrderResponse> {
        val acceptedOrder = employeeOrderService.acceptOrder(orderId)
        return ResponseEntity.ok(acceptedOrder)
    }

    @PatchMapping("/{orderId}/cancel")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun cancelOrder(@PathVariable orderId: Long): ResponseEntity<EmployeeOrderResponse> {
        val cancelledOrder = employeeOrderService.cancelOrder(orderId)
        return ResponseEntity.ok(cancelledOrder)
    }
}