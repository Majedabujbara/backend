package com.university.backend.ingredient

import java.math.BigDecimal

/** Supported ingredient stock audit events. Values are persisted using these exact names. */
enum class IngredientStockMovementType {
    CENTRAL_MANUAL_INCREASE,
    CENTRAL_MANUAL_DECREASE,
    TRANSFER_OUT,
    TRANSFER_IN,
    ORDER_DEDUCTION,
    ORDER_RESTORATION,
    SOFT_DELETE,
    RESTORE
}

/** Records a completed ingredient movement inside the caller's transaction. */
interface IngredientStockHistoryRecorder {
    fun recordMovement(
        ingredientId: Int,
        movementType: IngredientStockMovementType,
        previousQuantity: BigDecimal,
        newQuantity: BigDecimal,
        unit: IngredientUnit,
        actorId: Long,
        cafeteriaId: Int? = null
    )
}
