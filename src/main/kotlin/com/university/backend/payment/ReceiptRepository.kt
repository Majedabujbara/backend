package com.university.backend.payment

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ReceiptRepository : JpaRepository<Receipt, Long> {

    @Query(
        """
        SELECT r FROM Receipt r
        JOIN FETCH r.order o
        LEFT JOIN FETCH o.items
        WHERE o.cafeteria.cafeteriaId = :cafeteriaId
        ORDER BY r.issuedAt DESC
        """
    )
    fun findAllByCafeteriaIdOrderByIssuedAtDesc(@Param("cafeteriaId") cafeteriaId: Int): List<Receipt>

    @Query(
        """
        SELECT COUNT(r) FROM Receipt r
        WHERE r.receiptNumber LIKE :prefixPattern
        """
    )
    fun countByReceiptNumberPrefix(@Param("prefixPattern") prefixPattern: String): Long
}