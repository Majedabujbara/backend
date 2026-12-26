package com.university.backend.item.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.university.backend.ingredient.IngredientUnit
import com.university.backend.ingredient.ItemIngredient
import jakarta.validation.Valid
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Positive
import java.math.BigDecimal

data class RecipeIngredientRequest(
    val ingredientId: Int,

    @field:Positive(message = "Ingredient quantity must be greater than zero")
    @field:Digits(integer = 9, fraction = 3, message = "Ingredient quantity must have up to 9 integer digits and 3 decimal places")
    val quantity: BigDecimal,

    val unit: IngredientUnit,

    @param:JsonProperty("isRemovable")
    val isRemovable: Boolean = false
)

data class UpdateRecipeRequest(
    // [] removes the recipe
    @field:Valid
    val ingredients: List<RecipeIngredientRequest>
)

data class RecipeIngredientResponse(
    val ingredientId: Int,
    val name: String,
    val quantity: BigDecimal,
    val unit: IngredientUnit,
    @get:JsonProperty("isRemovable")
    val isRemovable: Boolean
) {
    companion object {
        fun from(row: ItemIngredient) = RecipeIngredientResponse(
            ingredientId = row.id.ingredientId,
            name = row.ingredient.name,
            quantity = row.quantityRequired,
            unit = row.unit,
            isRemovable = row.removable
        )
    }
}
