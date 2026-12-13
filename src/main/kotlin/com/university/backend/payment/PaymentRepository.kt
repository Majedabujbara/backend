package com.university.backend.payment

import org.springframework.data.jpa.repository.JpaRepository

interface PaymentRepository : JpaRepository<Payment, Long> {
    fun findByReceiptId(receiptId: Long): Payment?
    fun existsByReceiptId(receiptId: Long): Boolean
}