package com.university.backend.payment

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface PaymentRepository : JpaRepository<Payment, Long> {

    // Loads payments with their receipt, order and order items in a single query,
    // so building the receipts list needs no extra query per receipt (no N+1).
    @Query("""
        SELECT DISTINCT p FROM Payment p
        JOIN FETCH p.receipt r
        JOIN FETCH r.order o
        LEFT JOIN FETCH o.items
        WHERE o.cafeteria.cafeteriaId = :cafeteriaId
        ORDER BY r.issuedAt DESC
    """)
    fun findAllWithReceiptAndItemsByCafeteriaId(@Param("cafeteriaId") cafeteriaId: Int): List<Payment>
}
