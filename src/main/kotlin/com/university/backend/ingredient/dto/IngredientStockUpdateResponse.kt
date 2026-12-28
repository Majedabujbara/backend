package com.university.backend.ingredient.dto

import com.university.backend.ingredient.IngredientStockUpdate
import com.university.backend.ingredient.IngredientUnit
import java.math.BigDecimal
import java.time.LocalDateTime

data class IngredientStockUpdateResponse(
    val id: Long,
    val ingredientId: Int,
    val ingredientName: String,
    val movementType: String,
    val previousQuantity: BigDecimal,
    val newQuantity: BigDecimal,
    val unit: IngredientUnit,
    val actorId: Long,
    val actorName: String,
    val cafeteriaId: Int?,
    val updatedAt: LocalDateTime,
    val discardedQuantity: BigDecimal
) {
    companion object {
        fun from(update: IngredientStockUpdate) = IngredientStockUpdateResponse(
            id = requireNotNull(update.id),
            ingredientId = requireNotNull(update.ingredient.id),
            ingredientName = update.ingredient.name,
            movementType = update.movementType.name,
            previousQuantity = update.previousQuantity,
            newQuantity = update.newQuantity,
            unit = update.unit,
            actorId = requireNotNull(update.employee.id),
            actorName = update.employee.fullName,
            cafeteriaId = update.cafeteria?.cafeteriaId,
            updatedAt = update.updatedAt,
            discardedQuantity = update.discardedQuantity
        )
    }
}
