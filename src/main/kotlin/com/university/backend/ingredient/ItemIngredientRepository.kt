package com.university.backend.ingredient

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ItemIngredientRepository : JpaRepository<ItemIngredient, ItemIngredientId> {

    @Query(
        """
        SELECT CASE WHEN COUNT(ii) > 0 THEN true ELSE false END
        FROM ItemIngredient ii
        WHERE ii.ingredient.id = :ingredientId
        """
    )
    fun existsByIngredientId(@Param("ingredientId") ingredientId: Int): Boolean

    @Query(
        """
        SELECT CASE WHEN COUNT(ii) > 0 THEN true ELSE false END
        FROM ItemIngredient ii
        JOIN Stock s ON s.item.id = ii.item.id
        WHERE s.cafeteria.cafeteriaId = :cafeteriaId
          AND ii.ingredient.id = :ingredientId
        """
    )
    fun existsLinkedItemInCafeteria(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("ingredientId") ingredientId: Int
    ): Boolean

    @Query(
        """
    SELECT ii FROM ItemIngredient ii
    WHERE ii.item.itemId = :itemId
    """
    )
    fun findAllByItemId(
        @Param("itemId") itemId: Int
    ): List<ItemIngredient>
}