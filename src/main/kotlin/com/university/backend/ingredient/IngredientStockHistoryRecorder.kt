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

/**
 * Maps this module's movement names onto the persisted [IngredientMovementType] values
 * stored in the ingredient_stock_updates table (see IngredientStockUpdate).
 */
fun IngredientStockMovementType.toMovementType(): IngredientMovementType = when (this) {
    IngredientStockMovementType.CENTRAL_MANUAL_INCREASE,
    IngredientStockMovementType.CENTRAL_MANUAL_DECREASE,
    IngredientStockMovementType.SOFT_DELETE,
    IngredientStockMovementType.RESTORE -> IngredientMovementType.CENTRAL_ADJUSTMENT

    IngredientStockMovementType.TRANSFER_OUT -> IngredientMovementType.TRANSFER_OUT
    IngredientStockMovementType.TRANSFER_IN -> IngredientMovementType.TRANSFER_IN
    IngredientStockMovementType.ORDER_DEDUCTION -> IngredientMovementType.ORDER_DEDUCTION
    IngredientStockMovementType.ORDER_RESTORATION -> IngredientMovementType.ORDER_CANCEL_RESTORE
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
