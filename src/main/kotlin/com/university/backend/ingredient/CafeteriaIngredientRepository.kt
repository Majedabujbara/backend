package com.university.backend.ingredient

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CafeteriaIngredientRepository : JpaRepository<CafeteriaIngredient, Int> {

    @Query("SELECT ci FROM CafeteriaIngredient ci WHERE ci.cafeteria.cafeteriaId = :cafeteriaId")
    fun findAllByCafeteriaId(@Param("cafeteriaId") cafeteriaId: Int): List<CafeteriaIngredient>

    @Query(
        """
        SELECT ci FROM CafeteriaIngredient ci
        WHERE ci.cafeteria.cafeteriaId = :cafeteriaId
          AND ci.active = true
          AND ci.deletedAt IS NULL
        """
    )
    fun findAllByCafeteriaIdAndActiveTrueAndDeletedAtIsNull(
        @Param("cafeteriaId") cafeteriaId: Int
    ): List<CafeteriaIngredient>

    @Query(
        """
        SELECT ci FROM CafeteriaIngredient ci
        WHERE ci.cafeteria.cafeteriaId = :cafeteriaId
          AND ci.ingredient.id = :ingredientId
        """
    )
    fun findByCafeteriaIdAndIngredientId(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("ingredientId") ingredientId: Int
    ): CafeteriaIngredient?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        SELECT ci FROM CafeteriaIngredient ci
        WHERE ci.cafeteria.cafeteriaId = :cafeteriaId
          AND ci.ingredient.id = :ingredientId
        """
    )
    fun findByCafeteriaIdAndIngredientIdForUpdate(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("ingredientId") ingredientId: Int
    ): CafeteriaIngredient?
}