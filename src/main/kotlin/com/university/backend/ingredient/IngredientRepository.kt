package com.university.backend.ingredient

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface IngredientRepository : JpaRepository<Ingredient, Int> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Ingredient i WHERE i.id = :ingredientId")
    fun findByIdForUpdate(@Param("ingredientId") ingredientId: Int): Ingredient?

    fun findAllByActiveTrueAndDeletedAtIsNull(): List<Ingredient>
}