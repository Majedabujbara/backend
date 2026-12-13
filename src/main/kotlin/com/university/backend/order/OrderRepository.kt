package com.university.backend.order

import org.springframework.data.jpa.repository.JpaRepository

interface OrderRepository : JpaRepository<Order, Long> {

    fun findAllByCustomer_IdOrderByCreatedAtDesc(customerId: Long): List<Order>
}
