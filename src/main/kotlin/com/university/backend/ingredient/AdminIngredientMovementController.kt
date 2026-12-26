package com.university.backend.ingredient

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

// Read-only audit adapter for the frontend history screens (same data as
// GET /api/admin/ingredients/history, with filters). movementType is the
// canonical filter name.
@RestController
@RequestMapping("/api/admin/ingredient-stock-updates")
@PreAuthorize("hasRole('ADMIN')")
class AdminIngredientMovementController(
    private val movementService: IngredientMovementService
) {
    @GetMapping
    fun getHistory(
        @RequestParam(required = false) cafeteriaId: Int?,
        @RequestParam(required = false) ingredientId: Int?,
        @RequestParam(required = false) movementType: IngredientMovementType?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: LocalDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: LocalDateTime?
    ): ResponseEntity<List<IngredientMovementResponse>> =
        ResponseEntity.ok(movementService.getFilteredHistory(cafeteriaId, ingredientId, movementType, from, to))
}
