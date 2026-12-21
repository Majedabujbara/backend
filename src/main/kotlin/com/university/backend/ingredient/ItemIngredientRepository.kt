package com.university.backend.ingredient

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ItemIngredientRepository : JpaRepository<ItemIngredient, ItemIngredientId> {

    // Recipes of several items with their ingredients, in one query
    @Query("""
        SELECT r FROM ItemIngredient r
        JOIN FETCH r.ingredient i
        WHERE r.id.itemId IN :itemIds
        ORDER BY r.id.itemId, i.name
    """)
    fun findRecipes(@Param("itemIds") itemIds: Collection<Int>): List<ItemIngredient>
}
