package com.university.backend.ingredient

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CafeteriaIngredientRepository : JpaRepository<CafeteriaIngredient, Int> {

    fun findAllByCafeteria_CafeteriaIdAndActiveTrue(cafeteriaId: Int): List<CafeteriaIngredient>

    @Query("""
        SELECT ci FROM CafeteriaIngredient ci
        JOIN FETCH ci.ingredient i
        WHERE ci.cafeteria.cafeteriaId = :cafeteriaId
        ORDER BY i.name
    """)
    fun findAllByCafeteriaId(@Param("cafeteriaId") cafeteriaId: Int): List<CafeteriaIngredient>

    // Locks the balances in ingredient order, so two orders sharing ingredients
    // wait for each other instead of deadlocking
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT ci FROM CafeteriaIngredient ci
        WHERE ci.cafeteria.cafeteriaId = :cafeteriaId
          AND ci.ingredient.id IN :ingredientIds
        ORDER BY ci.ingredient.id
    """)
    fun findAllForUpdate(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("ingredientIds") ingredientIds: Collection<Int>
    ): List<CafeteriaIngredient>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT ci FROM CafeteriaIngredient ci
        WHERE ci.cafeteria.cafeteriaId = :cafeteriaId
          AND ci.ingredient.id = :ingredientId
    """)
    fun findByCafeteriaIdAndIngredientIdForUpdate(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("ingredientId") ingredientId: Int
    ): CafeteriaIngredient?
}
