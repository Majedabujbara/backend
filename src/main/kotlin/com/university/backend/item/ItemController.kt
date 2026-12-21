package com.university.backend.item

import com.university.backend.item.dto.CreateItemRequest
import com.university.backend.item.dto.ItemResponse
import com.university.backend.item.dto.UpdateItemRequest
import com.university.backend.item.dto.UpdateRecipeRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class ItemController(
    private val itemService: ItemService
) {

    // ================= ADMIN SHARED CATALOG (/api/admin/items) =================

    @GetMapping("/api/admin/items")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAllAdminItems(): ResponseEntity<List<ItemResponse>> {
        return ResponseEntity.ok(itemService.getAllActiveItems())
    }

    @GetMapping("/api/admin/items/{itemId}")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAdminItemById(@PathVariable itemId: Int): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.getActiveItemById(itemId))
    }

    @PostMapping("/api/admin/items")
    @PreAuthorize("hasRole('ADMIN')")
    fun createItem(@Valid @RequestBody request: CreateItemRequest): ResponseEntity<ItemResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(itemService.createItem(request))
    }

    @PutMapping("/api/admin/items/{itemId}")
    @PreAuthorize("hasRole('ADMIN')")
    fun updateItem(
        @PathVariable itemId: Int,
        @Valid @RequestBody request: UpdateItemRequest
    ): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.updateItem(itemId, request))
    }

    @PutMapping("/api/admin/items/{itemId}/recipe")
    @PreAuthorize("hasRole('ADMIN')")
    fun updateRecipe(
        @PathVariable itemId: Int,
        @Valid @RequestBody request: UpdateRecipeRequest
    ): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.updateRecipe(itemId, request))
    }

    @DeleteMapping("/api/admin/items/{itemId}")
    @PreAuthorize("hasRole('ADMIN')")
    fun deleteItem(@PathVariable itemId: Int): ResponseEntity<Void> {
        itemService.deleteItem(itemId)
        return ResponseEntity.noContent().build()
    }

    // ================= EMPLOYEE READ-ONLY CATALOG (/api/employee/catalog-items) =================

    // الموظف يقرأ الأصناف الفعالة فقط لاختيارها في مخزون كافيتريته، بدون إنشاء أو تعديل أو حذف
    @GetMapping("/api/employee/catalog-items")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun getEmployeeCatalogItems(): ResponseEntity<List<ItemResponse>> {
        return ResponseEntity.ok(itemService.getAllActiveItems())
    }

    @GetMapping("/api/employee/catalog-items/{itemId}")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun getEmployeeCatalogItemById(@PathVariable itemId: Int): ResponseEntity<ItemResponse> {
        return ResponseEntity.ok(itemService.getActiveItemById(itemId))
    }
}