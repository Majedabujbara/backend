package com.university.backend.ingredient

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/ingredients")
@PreAuthorize("hasRole('ADMIN')")
class AdminIngredientController(
    private val adminIngredientService: AdminIngredientService,
    private val movementService: IngredientMovementService
) {

    @GetMapping
    fun getIngredients(
        @RequestParam(defaultValue = "false") includeDeleted: Boolean
    ): ResponseEntity<List<IngredientResponse>> =
        ResponseEntity.ok(adminIngredientService.getIngredients(includeDeleted))

    @GetMapping("/history")
    fun getHistory(): ResponseEntity<List<IngredientMovementResponse>> =
        ResponseEntity.ok(movementService.getAllHistory())

    @PostMapping
    fun createIngredient(@Valid @RequestBody request: CreateIngredientRequest): ResponseEntity<IngredientResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(adminIngredientService.createIngredient(request))

    @PutMapping("/{ingredientId}")
    fun updateIngredient(
        @PathVariable ingredientId: Int,
        @Valid @RequestBody request: UpdateIngredientRequest
    ): ResponseEntity<IngredientResponse> =
        ResponseEntity.ok(adminIngredientService.updateIngredient(ingredientId, request))

    @DeleteMapping("/{ingredientId}")
    fun softDeleteIngredient(@PathVariable ingredientId: Int): ResponseEntity<Void> {
        adminIngredientService.softDeleteIngredient(ingredientId)
        return ResponseEntity.noContent().build()
    }

    // Same style as the cafeteria restore route
    @PostMapping("/{ingredientId}")
    fun restoreIngredient(@PathVariable ingredientId: Int): ResponseEntity<IngredientResponse> =
        ResponseEntity.ok(adminIngredientService.restoreIngredient(ingredientId))
}
