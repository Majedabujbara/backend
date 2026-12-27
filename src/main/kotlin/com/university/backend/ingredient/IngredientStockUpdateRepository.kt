package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.person.Person
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.data.repository.query.Param

// The movement log can only be appended to and read: this extends the empty Repository
// instead of JpaRepository, so there is no delete method to call by mistake.
interface IngredientStockUpdateRepository : Repository<IngredientStockUpdate, Long>, IngredientStockUpdateRepositoryCustom {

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

    @Query("SELECT i FROM Ingredient i WHERE i.id = :id")
    fun findIngredient(@Param("id") id: Int): Ingredient?

    @Query("SELECT p FROM Person p WHERE p.id = :id")
    fun findActor(@Param("id") id: Long): Person?

    @Query("SELECT c FROM Cafeteria c WHERE c.cafeteriaId = :id")
    fun findCafeteria(@Param("id") id: Int): Cafeteria?

}
