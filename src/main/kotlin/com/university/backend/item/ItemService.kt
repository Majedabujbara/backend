package com.university.backend.item

import org.springframework.stereotype.Service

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
}