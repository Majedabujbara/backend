package com.university.backend.ingredient

import org.springframework.stereotype.Service

@Service
class IngredientCustomizationService {

    fun validateRemovedIngredients(
        recipeIngredients: List<ItemIngredient>,
        removedIngredientIds: List<Int>
    ) {
        require(removedIngredientIds.distinct().size == removedIngredientIds.size) {
            "Duplicate ingredient IDs are not allowed"
        }

        removedIngredientIds.forEach { ingredientId ->

            val recipeIngredient = recipeIngredients.find {
                it.ingredient.id == ingredientId
            }

            require(recipeIngredient != null) {
                "Ingredient $ingredientId does not belong to this item's recipe"
            }

            require(recipeIngredient.removable) {
                "Ingredient $ingredientId cannot be removed because it is required"
            }
        }
    }
}
