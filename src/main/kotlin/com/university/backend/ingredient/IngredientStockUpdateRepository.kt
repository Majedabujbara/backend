package com.university.backend.ingredient

import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.data.repository.query.Param

// The movement log can only be appended to and read: this extends the empty Repository
// instead of JpaRepository, so there is no delete method to call by mistake.
interface IngredientStockUpdateRepository : Repository<IngredientStockUpdate, Long> {

    fun save(movement: IngredientStockUpdate): IngredientStockUpdate

    // What an order took from the cafeteria
    fun findAllByOrder_Id(orderId: Long): List<IngredientStockUpdate>

    fun existsByIngredient_Id(ingredientId: Int): Boolean

    // Newest first. cafeteriaId = null returns the central stock and every cafeteria.
    @Query("""
        SELECT m FROM IngredientStockUpdate m
        JOIN FETCH m.ingredient
        JOIN FETCH m.employee
        LEFT JOIN FETCH m.cafeteria c
        WHERE :cafeteriaId IS NULL OR c.cafeteriaId = :cafeteriaId
        ORDER BY m.id DESC
    """)
    fun findHistory(@Param("cafeteriaId") cafeteriaId: Int?): List<IngredientStockUpdate>
}
