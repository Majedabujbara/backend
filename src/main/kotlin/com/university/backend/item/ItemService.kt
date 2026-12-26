package com.university.backend.item

import com.university.backend.ingredient.ItemIngredientRepository
import com.university.backend.item.dto.CreateItemRequest
import com.university.backend.item.dto.ItemResponse
import com.university.backend.item.dto.UpdateItemRequest
import com.university.backend.item.dto.UpdateRecipeRequest
import com.university.backend.item.exceptions.ItemNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode

@Service
class ItemService(
    private val itemRepository: ItemRepository,
    private val itemRecipeService: ItemRecipeService,
    private val itemIngredientRepository: ItemIngredientRepository
) {

    @Transactional(readOnly = true)
    fun getAllActiveItems(): List<ItemResponse> {
        val items = itemRepository.findAllByActiveTrueOrderByItemIdAsc()
        val recipes = itemIngredientRepository
            .findRecipes(items.mapNotNull { it.itemId })
            .groupBy { it.id.itemId }
        return items.map { ItemResponse.from(it, recipes[it.itemId].orEmpty()) }
    }

    @Transactional(readOnly = true)
    fun getActiveItemById(itemId: Int): ItemResponse {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw ItemNotFoundException("Active item not found with id: $itemId")

        return toResponse(item)
    }

    @Transactional
    fun createItem(request: CreateItemRequest): ItemResponse {
        val normalizedName = normalizeName(request.name)
        val normalizedPrice = normalizeAndValidatePrice(request.price)

        if (itemRepository.existsByNameIgnoreCaseAndActiveTrue(normalizedName)) {
            throw IllegalArgumentException("Active item with name '$normalizedName' already exists")
        }

        val item = Item(
            name = normalizedName,
            price = normalizedPrice,
            active = true,
            imageUrl = normalizeOptional(request.imageUrl),
            description = normalizeOptional(request.description)
        )

        val savedItem = itemRepository.save(item)
        request.ingredients?.let { itemRecipeService.replaceRecipe(savedItem, it) }
        return toResponse(savedItem)
    }

    @Transactional
    fun updateItem(itemId: Int, request: UpdateItemRequest): ItemResponse {
        val item = itemRepository.findActiveByIdForUpdate(itemId)
            ?: throw ItemNotFoundException("Active item not found with id: $itemId")

        val normalizedName = normalizeName(request.name)
        val normalizedPrice = normalizeAndValidatePrice(request.price)

        if (itemRepository.existsByNameIgnoreCaseAndActiveTrueAndItemIdNot(normalizedName, itemId)) {
            throw IllegalArgumentException("Active item with name '$normalizedName' already exists")
        }

        item.name = normalizedName
        item.price = normalizedPrice
        item.imageUrl = normalizeOptional(request.imageUrl)
        item.description = normalizeOptional(request.description)

        // Left out = keep the recipe, [] = remove it
        request.ingredients?.let { itemRecipeService.replaceRecipe(item, it) }
        return toResponse(itemRepository.save(item))
    }

    @Transactional
    fun updateRecipe(itemId: Int, request: UpdateRecipeRequest): ItemResponse {
        val item = itemRepository.findActiveByIdForUpdate(itemId)
            ?: throw ItemNotFoundException("Active item not found with id: $itemId")

        itemRecipeService.replaceRecipe(item, request.ingredients)
        return toResponse(item)
    }

    @Transactional
    fun deleteItem(itemId: Int) {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw ItemNotFoundException("Active item not found with id: $itemId")

        item.active = false
        itemRepository.save(item)
    }

    private fun toResponse(item: Item): ItemResponse =
        ItemResponse.from(item, itemIngredientRepository.findRecipes(listOf(requireNotNull(item.itemId))))

    private fun normalizeName(rawName: String): String {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Item name cannot be empty")
        }
        return trimmed
    }

    private fun normalizeOptional(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

    private fun normalizeAndValidatePrice(rawPrice: BigDecimal): BigDecimal {
        val scaledPrice = rawPrice.setScale(2, RoundingMode.HALF_UP)
        if (scaledPrice <= BigDecimal.ZERO) {
            throw IllegalArgumentException("Price must be greater than zero")
        }
        return scaledPrice
    }
}