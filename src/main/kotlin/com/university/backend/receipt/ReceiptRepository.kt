package com.university.backend.receipt

import org.springframework.data.jpa.repository.JpaRepository

interface ReceiptRepository : JpaRepository<Receipt, Long> {
    fun findByReceiptNumber(receiptNumber: String): Receipt?
    fun findByOrderId(orderId: Long): Receipt?
    fun existsByOrderId(orderId: Long): Boolean
}