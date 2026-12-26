package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.order.Order
import com.university.backend.person.PersonRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

/** The shared movement log for central stock, cafeteria stock and orders. */
@Service
class IngredientMovementService(
    private val movementRepository: IngredientStockUpdateRepository,
    private val personRepository: PersonRepository
) {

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
        order: Order? = null
    ) {
        movementRepository.save(IngredientStockUpdate().apply {
            this.movementType = type
            this.ingredient = ingredient
            this.cafeteria = cafeteria
            this.previousQuantity = previousQuantity
            this.newQuantity = newQuantity
            this.unit = ingredient.baseUnit
            this.employee = personRepository.getReferenceById(performedByUserId)
            this.order = order
        })
    }

    @Transactional(readOnly = true)
    fun getAllHistory(): List<IngredientMovementResponse> =
        movementRepository.findHistory(null).map(IngredientMovementResponse::from)

    @Transactional(readOnly = true)
    fun getCafeteriaHistory(cafeteriaId: Int): List<IngredientMovementResponse> =
        movementRepository.findHistory(cafeteriaId).map(IngredientMovementResponse::from)
}
