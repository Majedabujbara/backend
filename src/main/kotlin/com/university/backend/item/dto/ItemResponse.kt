package com.university.backend.item.dto

import com.university.backend.ingredient.ItemIngredient
import com.university.backend.item.Item
import java.math.BigDecimal

data class ItemResponse(
    val itemId: Int,
    val name: String,
    val price: BigDecimal,
    val active: Boolean,
    // Empty for a ready-made item
    val ingredients: List<RecipeIngredientResponse>,
    val imageUrl: String?,
    val description: String?
) {
    companion object {
        fun from(item: Item, recipe: List<ItemIngredient>): ItemResponse {
            return ItemResponse(
                itemId = requireNotNull(item.itemId) {
                    "Saved item must have an ID"
                },
                name = item.name,
                price = item.price,
                active = item.active,
                ingredients = recipe.map(RecipeIngredientResponse::from),
                imageUrl = item.imageUrl,
                description = item.description
            )
        }
    }
}