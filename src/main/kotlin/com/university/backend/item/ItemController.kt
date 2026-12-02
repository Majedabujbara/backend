package com.university.backend.item

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import jakarta.validation.Valid

@RestController
@RequestMapping("/api/items")
open class ItemController(
    private val itemService: ItemService
) {
    @GetMapping
    fun getAllActiveItems(): ResponseEntity<List<ItemResponse>> {
        return ResponseEntity.ok(itemService.getAllActiveItems())
    }

    @GetMapping("/{itemId}")
    fun getActiveItemById(@PathVariable itemId: Int): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.getActiveItemById(itemId))
    }
    @PutMapping("/{itemId}")
    fun updateItem(
        @PathVariable itemId: Int,
        @Valid @RequestBody request: UpdateItemRequest
    ): ResponseEntity<ItemResponse> {


        val updatedItem = itemService.updateItem(
            itemId = itemId,
            name = request.name,
            price = request.price
        )

        return ResponseEntity.ok(updatedItem)
    }

    @DeleteMapping("/{itemId}")
    fun deleteItem(@PathVariable itemId: Int): ResponseEntity<Void> {
        itemService.deleteItem(itemId)
        return ResponseEntity.noContent().build()
    }
}