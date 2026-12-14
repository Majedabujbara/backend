package com.university.backend.payment

import org.springframework.data.jpa.repository.JpaRepository

interface ReceiptRepository : JpaRepository<Receipt, Long> {
    fun existsByOrder_Id(orderId: Long): Boolean
}
