package com.university.backend.ingredient

import org.springframework.data.jpa.repository.JpaRepository

interface OrderItemRemovedIngredientRepository :
    JpaRepository<OrderItemRemovedIngredient, Long> {

    fun findAllByOrderItem_Id(orderItemId: Long): List<OrderItemRemovedIngredient>
}