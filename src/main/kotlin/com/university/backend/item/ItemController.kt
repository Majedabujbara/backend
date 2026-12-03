package com.university.backend.item

import com.university.backend.item.dto.CreateItemRequest
import com.university.backend.item.dto.UpdateItemRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@PreAuthorize("hasRole('ADMIN')")
class ItemController(
    private val itemService: ItemService
) {

    // ================= ADMIN ITEMS (/api/admin/items) =================

    @GetMapping("/api/admin/items")
    fun getAllAdminItems(): ResponseEntity<List<ItemResponse>> {
        return ResponseEntity.ok(itemService.getAllActiveItems())
    }

    @GetMapping("/api/admin/items/{itemId}")
    fun getAdminItemById(@PathVariable itemId: Int): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.getActiveItemById(itemId))
    }

    @PostMapping("/api/admin/items")
    fun createItem(@Valid @RequestBody request: CreateItemRequest): ResponseEntity<ItemResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(itemService.createItem(request))
    }

    @PutMapping("/api/admin/items/{itemId}")
    fun updateItem(
        @PathVariable itemId: Int,
        @Valid @RequestBody request: UpdateItemRequest
    ): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.updateItem(itemId, request))
    }

    @DeleteMapping("/api/admin/items/{itemId}")
    fun deleteItem(@PathVariable itemId: Int): ResponseEntity<Void> {
        itemService.deleteItem(itemId)
        return ResponseEntity.noContent().build()
    }

    // ================= RESTRICTED ROUTES (ADMIN ONLY) =================

    @GetMapping("/api/employees/items")
    fun getEmployeeItemsRestricted(): ResponseEntity<List<ItemResponse>> {
        return ResponseEntity.ok(itemService.getAllActiveItems())
    }

    @GetMapping("/api/employees/items/{itemId}")
    fun getEmployeeItemByIdRestricted(@PathVariable itemId: Int): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.getActiveItemById(itemId))
    }

    @GetMapping("/api/customers/items")
    fun getCustomerItemsRestricted(): ResponseEntity<List<ItemResponse>> {
        return ResponseEntity.ok(itemService.getAllActiveItems())
    }

    @GetMapping("/api/customers/items/{itemId}")
    fun getCustomerItemByIdRestricted(@PathVariable itemId: Int): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.getActiveItemById(itemId))
    }
}