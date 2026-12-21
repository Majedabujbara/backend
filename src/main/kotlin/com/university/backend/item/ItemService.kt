package com.university.backend.item

import com.university.backend.item.dto.CreateItemRequest
import com.university.backend.item.dto.ItemResponse
import com.university.backend.item.dto.UpdateItemRequest
import com.university.backend.item.exceptions.ItemNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode

@Service
class ItemService(
    private val itemRepository: ItemRepository
) {

    @Transactional(readOnly = true)
    fun getAllActiveItems(): List<ItemResponse> {
        return itemRepository.findAllByActiveTrueOrderByItemIdAsc().map { item ->
            ItemResponse.from(item)
        }
    }

    @Transactional(readOnly = true)
    fun getActiveItemById(itemId: Int): ItemResponse {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw ItemNotFoundException("Active item not found with id: $itemId")

        return ItemResponse.from(item)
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

        return ItemResponse.from(itemRepository.save(item))
    }

    @Transactional
    fun updateItem(itemId: Int, request: UpdateItemRequest): ItemResponse {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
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

        return ItemResponse.from(itemRepository.save(item))
    }

    @Transactional
    fun deleteItem(itemId: Int) {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw ItemNotFoundException("Active item not found with id: $itemId")

        item.active = false
        itemRepository.save(item)
    }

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