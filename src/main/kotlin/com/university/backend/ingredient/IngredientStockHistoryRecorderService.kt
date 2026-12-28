package com.university.backend.ingredient

import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class IngredientStockHistoryRecorderService(
    private val ingredientStockUpdateRepository: IngredientStockUpdateRepository,
    private val movementService: IngredientMovementService
) : IngredientStockHistoryRecorder {

    @Transactional(propagation = Propagation.MANDATORY)
    override fun recordMovement(
        ingredientId: Int,
        movementType: IngredientStockMovementType,
        previousQuantity: BigDecimal,
        newQuantity: BigDecimal,
        unit: IngredientUnit,
        actorId: Long,
        cafeteriaId: Int?
    ) {
        require(ingredientId > 0) { "Ingredient ID must be positive" }
        require(actorId > 0) { "Actor ID must be positive" }
        require(cafeteriaId == null || cafeteriaId > 0) { "Cafeteria ID must be positive" }
        validateQuantity("Previous quantity", previousQuantity)
        validateQuantity("New quantity", newQuantity)
        require(movementType.name.length <= 40) { "Movement type exceeds 40 characters" }
        require(unit.name.length <= 16) { "Unit exceeds 16 characters" }

        val ingredient = ingredientStockUpdateRepository.findIngredient(ingredientId)
            ?: throw IllegalArgumentException("Ingredient not found: $ingredientId")
        val actor = ingredientStockUpdateRepository.findActor(actorId)
            ?: throw IllegalArgumentException("Actor not found: $actorId")
        val actorRole = actor.role?.roleName
        if (actorRole?.equals("ADMIN", ignoreCase = true) != true &&
            actorRole?.equals("EMPLOYEE", ignoreCase = true) != true
        ) {
            throw AccessDeniedException("Only Admin or Employee users can be recorded as movement actors")
        }
        val cafeteria = cafeteriaId?.let {
            ingredientStockUpdateRepository.findCafeteria(it)
                ?: throw IllegalArgumentException("Cafeteria not found: $it")
        }

        require(unit == ingredient.baseUnit) {
            "Quantity unit must match the ingredient base unit"
        }

        // Single write path: IngredientMovementService.record() persists the movement
        // (with the ingredient's base unit) inside the caller's transaction.
        movementService.record(
            movementType.toMovementType(),
            ingredient,
            cafeteria,
            previousQuantity,
            newQuantity,
            actorId
        )
    }

    private fun validateQuantity(label: String, quantity: BigDecimal) {
        require(quantity >= BigDecimal.ZERO) { "$label must not be negative" }
        require(quantity.scale() <= 3) { "$label must have at most 3 decimal places" }
        require(quantity <= MAX_QUANTITY) { "$label exceeds NUMERIC(14,3) capacity" }
    }

    private companion object {
        val MAX_QUANTITY: BigDecimal = BigDecimal("99999999999.999")
    }
}
