package com.university.backend.ingredient

import org.springframework.data.jpa.repository.JpaRepository

interface IngredientStockUpdateRepository : JpaRepository<IngredientStockUpdate, Long> {

    // What an order took from the cafeteria
    fun findAllByOrder_Id(orderId: Long): List<IngredientStockUpdate>
}
