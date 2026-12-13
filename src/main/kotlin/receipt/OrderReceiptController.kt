package com.university.backend.receipt

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping("/api/orders")
class OrderReceiptController(
    private val orderReceiptService: OrderReceiptService
) {

    @GetMapping("/{orderId}/receipt")
    fun getOrderReceipt(
        @PathVariable orderId: Long,
        principal: Principal
    ): ResponseEntity<ReceiptResponse> {
        val receipt = orderReceiptService.getReceipt(
            orderId = orderId,
            currentUserEmail = principal.name
        )
        return ResponseEntity.ok(receipt)
    }
}