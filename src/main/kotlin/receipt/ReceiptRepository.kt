package com.university.backend.receipt

import org.springframework.data.jpa.repository.JpaRepository

interface ReceiptRepository : JpaRepository<Receipt, Long> {
    fun findByOrderId(orderId: Long): Receipt?
}