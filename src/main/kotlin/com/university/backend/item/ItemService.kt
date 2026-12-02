package com.university.backend.item

import org.springframework.stereotype.Service
import java.math.BigDecimal

@Service
open class ItemService(
    private val itemRepository: ItemRepository
) {
    fun getAllActiveItems(): List<ItemResponse> {
        return itemRepository.findAllByActiveTrue().map { item ->
            ItemResponse.from(item)
        }
    }

    fun getActiveItemById(itemId: Int): ItemResponse {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw NoSuchElementException("Item not found with id: $itemId")

        return ItemResponse.from(item)
    }


    fun deleteItem(itemId: Int) {
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw NoSuchElementException("Item not found with id: $itemId")

        item.active = false

        itemRepository.save(item)
    }

    fun updateItem(
        itemId: Int,
        name: String,
        price: BigDecimal
    ): ItemResponse {

        // Check if item exists and is active
        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw NoSuchElementException("Item not found")

        // Validate name
        if (name.isBlank()) {
            throw IllegalArgumentException("Item name cannot be empty")
        }

        // Validate price
        if (price <= BigDecimal.ZERO) {
            throw IllegalArgumentException("Price must be greater than zero")
        }

        // Check duplicate name
        if (
            itemRepository.existsByNameIgnoreCaseAndActiveTrueAndItemIdNot(
                name.trim(),
                itemId
            )
        ) {
            throw IllegalArgumentException("Item name already exists")
        }

        // Update item
        item.name = name.trim()
        item.price = price

        val updatedItem = itemRepository.save(item)

        return ItemResponse.from(updatedItem)

    }
}