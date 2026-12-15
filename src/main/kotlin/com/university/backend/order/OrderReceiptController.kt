package com.university.backend.order

import com.university.backend.order.dto.OrderReceiptResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/orders")
class OrderReceiptController(
    private val orderReceiptService: OrderReceiptService
) {

    @GetMapping("/{orderId}/receipt")
    fun getOrderReceipt(@PathVariable orderId: Long): ResponseEntity<OrderReceiptResponse> {
        val receipt = orderReceiptService.getOrderReceipt(orderId)
        return ResponseEntity.ok(receipt)
    }
}