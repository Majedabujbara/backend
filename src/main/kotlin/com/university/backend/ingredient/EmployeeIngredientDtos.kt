package com.university.backend.ingredient

import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.time.LocalDateTime

data class PullIngredientStockRequest(
    val ingredientId: Int,

    // In the ingredient's base unit
    @field:Positive(message = "Quantity must be greater than zero")
    @field:Digits(integer = 11, fraction = 3, message = "Quantity must have up to 11 integer digits and 3 decimal places")
    val quantity: BigDecimal
)

/** An active central ingredient that an employee can pull from. */
data class CentralIngredientResponse(
    val ingredientId: Int,
    val name: String,
    val baseUnit: IngredientUnit,
    val stockQuantity: BigDecimal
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