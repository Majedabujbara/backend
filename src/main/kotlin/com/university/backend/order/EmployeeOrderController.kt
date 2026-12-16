package com.university.backend.order

import com.university.backend.order.dtos.EmployeeOrderResponse
import com.university.backend.payment.dtos.ConfirmPaymentResponse
import com.university.backend.security.CurrentUserProvider
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/employee/orders")
@PreAuthorize("hasRole('EMPLOYEE')")
class EmployeeOrderController(
    private val employeeOrderService: EmployeeOrderService,
    private val currentUserProvider: CurrentUserProvider
) {

    private fun resolveEmployeeCafeteriaId(requestedCafeteriaId: Int?): Int {
        val tokenCafeteriaId = currentUserProvider.requireCafeteriaId()
        if (requestedCafeteriaId != null && requestedCafeteriaId != tokenCafeteriaId) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied to this cafeteria's orders"
            )
        }
        return tokenCafeteriaId
    }

    @GetMapping
    fun getOrders(
        @RequestParam(required = false) status: OrderStatus?,
        @RequestParam(required = false) cafeteriaId: Int?
    ): ResponseEntity<List<EmployeeOrderResponse>> {
        val effectiveCafeteriaId = resolveEmployeeCafeteriaId(cafeteriaId)
        val orders = employeeOrderService.getEmployeeOrders(
            employeeCafeteriaId = effectiveCafeteriaId,
            status = status
        )
        return ResponseEntity.ok(orders)
    }

    @GetMapping("/{orderId}")
    fun getOrderDetails(
        @PathVariable orderId: Long,
        @RequestParam(required = false) cafeteriaId: Int?
    ): ResponseEntity<EmployeeOrderResponse> {
        val effectiveCafeteriaId = resolveEmployeeCafeteriaId(cafeteriaId)
        val details = employeeOrderService.getEmployeeOrderDetails(
            orderId = orderId,
            employeeCafeteriaId = effectiveCafeteriaId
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
    fun confirmPayment(@PathVariable orderId: Long): ResponseEntity<ConfirmPaymentResponse> {
        val result = employeeOrderService.confirmPayment(orderId)
        return ResponseEntity.status(HttpStatus.CREATED).body(result)
    }
}