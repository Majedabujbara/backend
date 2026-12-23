package com.university.backend.ingredient

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDateTime

data class CreateIngredientRequest(
    @field:NotBlank(message = "Ingredient name cannot be empty")
    @field:Size(max = 120, message = "Ingredient name must not exceed 120 characters")
    val name: String,

    @field:DecimalMin(value = "0", message = "Unit price must not be negative")
    @field:Digits(integer = 8, fraction = 2, message = "Unit price must have up to 8 integer digits and 2 decimal places")
    val unitPrice: BigDecimal,

    val baseUnit: IngredientUnit,

    @field:DecimalMin(value = "0", message = "Stock quantity must not be negative")
    @field:Digits(integer = 11, fraction = 3, message = "Stock quantity must have up to 11 integer digits and 3 decimal places")
    val stockQuantity: BigDecimal = BigDecimal.ZERO
)

data class UpdateIngredientRequest(
    @field:NotBlank(message = "Ingredient name cannot be empty")
    @field:Size(max = 120, message = "Ingredient name must not exceed 120 characters")
    val name: String,

    @field:DecimalMin(value = "0", message = "Unit price must not be negative")
    @field:Digits(integer = 8, fraction = 2, message = "Unit price must have up to 8 integer digits and 2 decimal places")
    val unitPrice: BigDecimal,

    val baseUnit: IngredientUnit,

    // Added to the current central stock. Leave it out to change only the details.
    @field:DecimalMin(value = "0", message = "Quantity to add must not be negative")
    @field:Digits(integer = 11, fraction = 3, message = "Quantity to add must have up to 11 integer digits and 3 decimal places")
    val quantityToAdd: BigDecimal = BigDecimal.ZERO
)

data class IngredientResponse(
    val ingredientId: Int,
    val name: String,
    val unitPrice: BigDecimal,
    val baseUnit: IngredientUnit,
    val stockQuantity: BigDecimal,
    val active: Boolean,
    val deletedAt: LocalDateTime?
) {
    companion object {
        fun from(ingredient: Ingredient) = IngredientResponse(
            ingredientId = requireNotNull(ingredient.id),
            name = ingredient.name,
            unitPrice = ingredient.unitPrice,
            baseUnit = ingredient.baseUnit,
            stockQuantity = ingredient.stockQuantity,
            active = ingredient.active,
            deletedAt = ingredient.deletedAt
        )
    }
}
