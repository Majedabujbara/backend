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

    @Query("SELECT COUNT(r) > 0 FROM ItemIngredient r WHERE r.id.ingredientId = :ingredientId")
    fun existsByIngredientId(@Param("ingredientId") ingredientId: Int): Boolean

    @Query("""
        SELECT i.name FROM ItemIngredient r JOIN r.item i
        WHERE r.id.ingredientId = :ingredientId AND i.active = true
        ORDER BY i.name
    """)
    fun findActiveItemNamesUsing(@Param("ingredientId") ingredientId: Int): List<String>

    // An active stock row is what marks an item as offered by a cafeteria
    @Query("""
        SELECT i.name FROM ItemIngredient r JOIN r.item i
        JOIN Stock s ON s.item = i
        WHERE r.id.ingredientId = :ingredientId AND i.active = true
          AND s.active = true AND s.cafeteria.cafeteriaId = :cafeteriaId
        ORDER BY i.name
    """)
    fun findOfferedItemNamesUsing(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("ingredientId") ingredientId: Int
    ): List<String>
}
