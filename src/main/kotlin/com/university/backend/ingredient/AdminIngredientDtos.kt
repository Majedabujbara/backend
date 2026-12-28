package com.university.backend.ingredient

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDateTime

data class CreateIngredientRequest(
    @field:NotBlank(message = "Ingredient name cannot be empty")
    @field:Size(min = 2, max = 120, message = "Ingredient name must be between 2 and 120 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF0-9]+(?: [A-Za-z\\u0600-\\u06FF0-9]+)*$",
        message = "Ingredient name must contain letters and numbers only, with a single space between words"
    )
    val name: String,

    @field:DecimalMin(value = "0", message = "Buy price must not be negative")
    @field:Digits(integer = 8, fraction = 2, message = "Buy price must have up to 8 integer digits and 2 decimal places")
    val buyPrice: BigDecimal,

    val baseUnit: IngredientUnit,

    @field:DecimalMin(value = "0", message = "Stock quantity must not be negative")
    @field:Digits(integer = 11, fraction = 3, message = "Stock quantity must have up to 11 integer digits and 3 decimal places")
    val stockQuantity: BigDecimal = BigDecimal.ZERO
)

data class UpdateIngredientRequest(
    @field:NotBlank(message = "Ingredient name cannot be empty")
    @field:Size(min = 2, max = 120, message = "Ingredient name must be between 2 and 120 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF0-9]+(?: [A-Za-z\\u0600-\\u06FF0-9]+)*$",
        message = "Ingredient name must contain letters and numbers only, with a single space between words"
    )
    val name: String,

    @field:DecimalMin(value = "0", message = "Buy price must not be negative")
    @field:Digits(integer = 8, fraction = 2, message = "Buy price must have up to 8 integer digits and 2 decimal places")
    val buyPrice: BigDecimal,

    val baseUnit: IngredientUnit,

    // Added to the current central stock. Leave it out to change only the details.
    @field:DecimalMin(value = "0", message = "Quantity to add must not be negative")
    @field:Digits(integer = 11, fraction = 3, message = "Quantity to add must have up to 11 integer digits and 3 decimal places")
    val quantityToAdd: BigDecimal = BigDecimal.ZERO
)

data class IngredientResponse(
    val ingredientId: Int,
    val name: String,
    val buyPrice: BigDecimal,
    val baseUnit: IngredientUnit,
    val stockQuantity: BigDecimal,
    val active: Boolean,
    val deletedAt: LocalDateTime?
) {
    companion object {
        fun from(ingredient: Ingredient) = IngredientResponse(
            ingredientId = requireNotNull(ingredient.id),
            name = ingredient.name,
            buyPrice = ingredient.buyPrice,
            baseUnit = ingredient.baseUnit,
            stockQuantity = ingredient.stockQuantity,
            active = ingredient.active,
            deletedAt = ingredient.deletedAt
        )
    }
}
