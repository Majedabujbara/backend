package com.university.backend.item

import com.university.backend.ingredient.IngredientRepository
import com.university.backend.ingredient.ItemIngredient
import com.university.backend.ingredient.ItemIngredientId
import com.university.backend.ingredient.ItemIngredientRepository
import com.university.backend.item.dto.RecipeIngredientRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
class ItemRecipeService(
    private val ingredientRepository: IngredientRepository,
    private val itemIngredientRepository: ItemIngredientRepository
) {

    // Replaces the whole recipe. Only the links change, never the ingredients or their balances.
    // MANDATORY: runs in the item's transaction, so the item and its recipe are saved together.
    @Transactional(propagation = Propagation.MANDATORY)
    fun replaceRecipe(item: Item, requested: List<RecipeIngredientRequest>) {
        val itemId = requireNotNull(item.itemId)

        val requestedIds = requested.map { it.ingredientId }
        require(requestedIds.size == requestedIds.toSet().size) { "Each ingredient can appear only once in a recipe" }

        // Locked, so an ingredient cannot be deleted or change its unit while it is being added
        val ingredients =
            if (requestedIds.isEmpty()) emptyMap()
            else ingredientRepository.findAllByIdForUpdate(requestedIds).associateBy { it.id }

        val current = itemIngredientRepository.findRecipes(listOf(itemId)).associateBy { it.id.ingredientId }
        itemIngredientRepository.deleteAll(current.values.filter { it.id.ingredientId !in requestedIds })

        for (line in requested) {
            val ingredient = ingredients[line.ingredientId]
            require(ingredient != null && ingredient.active) { "Active ingredient not found with id: ${line.ingredientId}" }
            require(line.unit.category == ingredient.baseUnit.category) {
                "${line.unit} cannot be used for ${ingredient.name}, which is measured in ${ingredient.baseUnit}"
            }

            val row = current[line.ingredientId] ?: ItemIngredient().apply {
                this.id = ItemIngredientId(itemId, line.ingredientId)
                this.item = item
                this.ingredient = ingredient
            }
            row.quantityRequired = line.quantity
            row.unit = line.unit
            row.removable = line.isRemovable
            itemIngredientRepository.save(row)
        }
    }
}
