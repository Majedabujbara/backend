package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.order.Order
import com.university.backend.person.PersonRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDateTime

/** The shared movement log for central stock, cafeteria stock and orders. */
@Service
class IngredientMovementService(
    private val movementRepository: IngredientStockUpdateRepository,
    private val personRepository: PersonRepository
) {

    @PersistenceContext
    private lateinit var entityManager: EntityManager

    // Call it in the same transaction that changes the balance (MANDATORY),
    // so a movement is never saved without its balance change, or the other way around.
    // cafeteria = null means the central stock. Quantities are in the ingredient's base unit.
    @Transactional(propagation = Propagation.MANDATORY)
    fun record(
        type: IngredientMovementType,
        ingredient: Ingredient,
        cafeteria: Cafeteria?,
        previousQuantity: BigDecimal,
        newQuantity: BigDecimal,
        performedByUserId: Long,
        order: Order? = null,
        discardedQuantity: BigDecimal = BigDecimal.ZERO
    ) {
        require(discardedQuantity >= BigDecimal.ZERO) { "Discarded quantity must not be negative" }
        movementRepository.save(IngredientStockUpdate().apply {
            this.movementType = type
            this.ingredient = ingredient
            this.cafeteria = cafeteria
            this.previousQuantity = previousQuantity
            this.newQuantity = newQuantity
            this.unit = ingredient.baseUnit
            this.employee = personRepository.getReferenceById(performedByUserId)
            this.order = order
            this.discardedQuantity = discardedQuantity
        })
    }

    @Transactional(readOnly = true)
    fun getAllHistory(): List<IngredientMovementResponse> =
        movementRepository.findHistory(null).map(IngredientMovementResponse::from)

    @Transactional(readOnly = true)
    fun getCafeteriaHistory(cafeteriaId: Int): List<IngredientMovementResponse> =
        movementRepository.findHistory(cafeteriaId).map(IngredientMovementResponse::from)

    // Criteria API: predicates are only added for non-null filters, so no
    // untyped null parameters reach PostgreSQL (which cannot infer their type).
    @Transactional(readOnly = true)
    fun getFilteredHistory(
        cafeteriaId: Int?,
        ingredientId: Int?,
        movementType: IngredientMovementType?,
        from: LocalDateTime?,
        to: LocalDateTime?
    ): List<IngredientMovementResponse> {
        val cb = entityManager.criteriaBuilder
        val query = cb.createQuery(IngredientStockUpdate::class.java)
        val movement = query.from(IngredientStockUpdate::class.java)
        movement.fetch<Ingredient, Any>("ingredient")
        movement.fetch<Ingredient, Any>("employee")
        movement.fetch<com.university.backend.cafeteria.Cafeteria, Any>("cafeteria")

        val predicates = mutableListOf<jakarta.persistence.criteria.Predicate>()
        if (cafeteriaId != null) predicates += cb.equal(
            movement.get<com.university.backend.cafeteria.Cafeteria>("cafeteria").get<Int>("cafeteriaId"), cafeteriaId
        )
        if (ingredientId != null) predicates += cb.equal(movement.get<Ingredient>("ingredient").get<Int>("id"), ingredientId)
        if (movementType != null) predicates += cb.equal(movement.get<IngredientMovementType>("movementType"), movementType)
        if (from != null) predicates += cb.greaterThanOrEqualTo(movement.get<LocalDateTime>("updatedAt"), from)
        if (to != null) predicates += cb.lessThanOrEqualTo(movement.get<LocalDateTime>("updatedAt"), to)

        query.select(movement)
            .where(*predicates.toTypedArray())
            .orderBy(cb.desc(movement.get<Long>("id")))

        return entityManager.createQuery(query).resultList.map(IngredientMovementResponse::from)
    }
}
