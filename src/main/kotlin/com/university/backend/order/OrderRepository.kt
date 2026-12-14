package com.university.backend.order

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface OrderRepository : JpaRepository<Order, Long> {

    fun findAllByCustomer_IdOrderByCreatedAtDesc(customerId: Long): List<Order>

    fun findByIdAndCustomer_Id(orderId: Long, customerId: Long): Order?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o FROM Order o
        WHERE o.id = :orderId
        AND o.customer.id = :customerId
    """)
    fun findByIdAndCustomer_IdForUpdate(
        @Param("orderId") orderId: Long,
        @Param("customerId") customerId: Long
    ): Order?
}
