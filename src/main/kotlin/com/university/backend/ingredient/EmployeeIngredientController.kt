package com.university.backend.ingredient

import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/employee/cafeterias/{cafeteriaId}/ingredients")
@PreAuthorize("hasRole('EMPLOYEE')")
class EmployeeIngredientController(
    private val employeeIngredientService: EmployeeIngredientService
) {

    @GetMapping
    fun getCafeteriaIngredients(@PathVariable cafeteriaId: Int): ResponseEntity<List<CafeteriaIngredientResponse>> =
        ResponseEntity.ok(employeeIngredientService.getCafeteriaIngredients(cafeteriaId))

    @GetMapping("/history")
    fun getHistory(@PathVariable cafeteriaId: Int): ResponseEntity<List<IngredientMovementResponse>> =
        ResponseEntity.ok(employeeIngredientService.getHistory(cafeteriaId))

    // Moves a quantity from the central stock to this cafeteria
    @PostMapping
    fun pullIngredient(
        @PathVariable cafeteriaId: Int,
        @Valid @RequestBody request: PullIngredientStockRequest
    ): ResponseEntity<PullIngredientStockResponse> =
        ResponseEntity.ok(employeeIngredientService.pullIngredientFromAdmin(cafeteriaId, request))

    @DeleteMapping("/{ingredientId}")
    fun softDeleteCafeteriaIngredient(
        @PathVariable cafeteriaId: Int,
        @PathVariable ingredientId: Int
    ): ResponseEntity<CafeteriaIngredientResponse> =
        ResponseEntity.ok(employeeIngredientService.softDeleteCafeteriaIngredient(cafeteriaId, ingredientId))

    @PostMapping("/{ingredientId}")
    fun restoreCafeteriaIngredient(
        @PathVariable cafeteriaId: Int,
        @PathVariable ingredientId: Int
    ): ResponseEntity<CafeteriaIngredientResponse> =
        ResponseEntity.ok(employeeIngredientService.restoreCafeteriaIngredient(cafeteriaId, ingredientId))
}
