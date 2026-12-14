package com.university.backend.payment

import com.university.backend.payment.dtos.CustomerReceiptResponse
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/customer/receipts")
@PreAuthorize("hasRole('CUSTOMER')")
class CustomerReceiptController(
    private val customerReceiptService: CustomerReceiptService
) {

    @GetMapping
    fun getMyReceipts(): ResponseEntity<List<CustomerReceiptResponse>> =
        ResponseEntity.ok(customerReceiptService.getMyReceipts())

    @GetMapping("/{receiptId}")
    fun getMyReceipt(@PathVariable receiptId: Long): ResponseEntity<CustomerReceiptResponse> =
        ResponseEntity.ok(customerReceiptService.getMyReceipt(receiptId))
}
