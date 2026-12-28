package com.university.backend.ingredient

import java.math.BigDecimal
import java.time.LocalDateTime

data class IngredientMovementResponse(
    val movementId: Long,
    val movementType: IngredientMovementType,
    val ingredientId: Int,
    val ingredientName: String,
    // null = central stock
    val cafeteriaId: Int?,
    val cafeteriaName: String?,
    val previousQuantity: BigDecimal,
    val newQuantity: BigDecimal,
    val changedQuantity: BigDecimal,
    val discardedQuantity: BigDecimal,
    val unit: IngredientUnit,
    // An admin, an employee, or the customer who placed the order
    val performedByUserId: Long,
    val performedByName: String,
    val orderId: Long?,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(movement: IngredientStockUpdate) = IngredientMovementResponse(
            movementId = requireNotNull(movement.id),
            movementType = movement.movementType,
            ingredientId = requireNotNull(movement.ingredient.id),
            ingredientName = movement.ingredient.name,
            cafeteriaId = movement.cafeteria?.cafeteriaId,
            cafeteriaName = movement.cafeteria?.name,
            previousQuantity = movement.previousQuantity,
            newQuantity = movement.newQuantity,
            changedQuantity = movement.newQuantity - movement.previousQuantity,
            discardedQuantity = movement.discardedQuantity,
            unit = movement.unit,
            performedByUserId = requireNotNull(movement.employee.id),
            performedByName = movement.employee.fullName,
            orderId = movement.order?.id,
            updatedAt = movement.updatedAt
        )
    }
}
