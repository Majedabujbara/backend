package com.university.backend.ingredient

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface IngredientRepository : JpaRepository<Ingredient, Int> {

    fun findAllByOrderByNameAsc(): List<Ingredient>

    fun findAllByActiveTrueOrderByNameAsc(): List<Ingredient>

    fun findFirstByNameIgnoreCase(name: String): Ingredient?

    // Requests using the same name, in any letter case, wait for each other until the transaction ends
    @Query(
        value = "SELECT 1 FROM pg_advisory_xact_lock(hashtext('ingredient:' || lower(:name)))",
        nativeQuery = true
    )
    fun lockName(@Param("name") name: String): Int

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Ingredient i WHERE i.id = :ingredientId")
    fun findByIdForUpdate(@Param("ingredientId") ingredientId: Int): Ingredient?

    // Always locked in id order, so two recipes sharing ingredients cannot deadlock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Ingredient i WHERE i.id IN :ingredientIds ORDER BY i.id")
    fun findAllByIdForUpdate(@Param("ingredientIds") ingredientIds: Collection<Int>): List<Ingredient>
}
