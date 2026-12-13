package com.university.backend.payment

import org.springframework.data.jpa.repository.JpaRepository

interface PaymentRepository : JpaRepository<Payment, Long> {
    fun findByReceiptReceiptId(receiptId: Long): Payment?
    fun existsByReceiptReceiptId(receiptId: Long): Boolean
}