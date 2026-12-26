package com.university.backend.order

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface OrderRepository : JpaRepository<Order, Long> {

    @Query("""
        SELECT DISTINCT o FROM Order o
        JOIN FETCH o.cafeteria c
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.stock s
        LEFT JOIN FETCH s.item
        WHERE c.cafeteriaId = :cafeteriaId
          AND (:status IS NULL OR o.status = :status)
        ORDER BY o.createdAt DESC
    """)
    fun findEmployeeOrders(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("status") status: OrderStatus?
    ): List<Order>

    fun countByCafeteria_CafeteriaIdAndStatus(cafeteriaId: Int, status: OrderStatus): Long

    fun countByCustomer_IdAndStatus(customerId: Long, status: OrderStatus): Long

    fun findAllByCustomer_IdAndStatus(customerId: Long, status: OrderStatus): List<Order>

    @Query("""
        SELECT o FROM Order o
        WHERE o.cafeteria.cafeteriaId = :cafeteriaId
          AND o.status = :status
    """)
    fun findAllByCafeteriaIdAndStatus(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("status") status: OrderStatus
    ): List<Order>

    @Query("""
        SELECT o FROM Order o
        JOIN FETCH o.cafeteria c
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.stock s
        LEFT JOIN FETCH s.item
        WHERE o.id = :orderId
    """)
    fun findDetailsById(@Param("orderId") orderId: Long): Order?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    fun findByIdForUpdate(@Param("orderId") orderId: Long): Order?

    @Query("""
        SELECT o.cafeteria.cafeteriaId
        FROM Order o
        WHERE o.id = :orderId
    """)
    fun findCafeteriaIdByOrderId(@Param("orderId") orderId: Long): Int?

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