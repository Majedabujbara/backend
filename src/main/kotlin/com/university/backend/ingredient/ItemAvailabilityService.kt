package com.university.backend.ingredient

import org.springframework.stereotype.Service
import java.math.BigDecimal

@Service
class ItemAvailabilityService(
    private val itemIngredientRepository: ItemIngredientRepository,
    private val cafeteriaIngredientRepository: CafeteriaIngredientRepository
) {

    fun isItemAvailable(
        itemId: Int,
        cafeteriaId: Int,
        itemStockQuantity: Int
    ): Boolean {

        val recipeIngredients =
            itemIngredientRepository.findAllByItemId(itemId)

        if (recipeIngredients.isEmpty()) {
            return itemStockQuantity > 0
        }

        val availableIngredients =
            cafeteriaIngredientRepository
                .findAllByCafeteriaIdAndActiveTrueAndDeletedAtIsNull(cafeteriaId)

        return recipeIngredients.all { recipeIngredient ->

            val cafeteriaIngredient = availableIngredients.find {
                it.ingredient.id == recipeIngredient.ingredient.id
            }

            if (cafeteriaIngredient == null ||
                !cafeteriaIngredient.ingredient.active ||
                cafeteriaIngredient.ingredient.deletedAt != null
            ) {
                return@all false
            }

            val availableQuantity = cafeteriaIngredient.ingredient.baseUnit.convertTo(
                cafeteriaIngredient.quantity,
                recipeIngredient.unit
            )

            availableQuantity >= recipeIngredient.quantityRequired
        }
    }
}
