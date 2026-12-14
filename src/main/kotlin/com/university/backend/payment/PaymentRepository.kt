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

    // All receipts of one customer, newest first, loaded in a single query (no N+1).
    @Query("""
        SELECT DISTINCT p FROM Payment p
        JOIN FETCH p.receipt r
        JOIN FETCH r.order o
        LEFT JOIN FETCH o.items
        WHERE o.customer.id = :customerId
        ORDER BY r.issuedAt DESC
    """)
    fun findAllWithReceiptAndItemsByCustomerId(@Param("customerId") customerId: Long): List<Payment>

    // One receipt, found only if its order belongs to this customer (ownership check in the query).
    @Query("""
        SELECT p FROM Payment p
        JOIN FETCH p.receipt r
        JOIN FETCH r.order o
        LEFT JOIN FETCH o.items
        WHERE r.id = :receiptId
          AND o.customer.id = :customerId
    """)
    fun findByReceiptIdAndCustomerId(
        @Param("receiptId") receiptId: Long,
        @Param("customerId") customerId: Long
    ): Payment?
}
