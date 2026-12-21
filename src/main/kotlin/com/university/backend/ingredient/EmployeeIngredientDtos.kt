package com.university.backend.ingredient

import java.math.BigDecimal
import java.time.LocalDateTime

data class PullIngredientStockRequest(
    val ingredientId: Int,
    val quantity: BigDecimal
)

data class CafeteriaIngredientResponse(
    val cafeteriaIngredientId: Int?,
    val cafeteriaId: Int,
    val ingredientId: Int,
    val ingredientName: String,
    val baseUnit: IngredientUnit,
    val quantity: BigDecimal,
    val active: Boolean,
    val deletedAt: LocalDateTime?
)

data class PullIngredientStockResponse(
    val cafeteriaId: Int,
    val ingredientId: Int,
    val ingredientName: String,
    val unit: IngredientUnit,
    val pulledQuantity: BigDecimal,
    val adminPreviousQuantity: BigDecimal,
    val adminNewQuantity: BigDecimal,
    val cafeteriaPreviousQuantity: BigDecimal,
    val cafeteriaNewQuantity: BigDecimal,
    val active: Boolean,
    val deletedAt: LocalDateTime?
)