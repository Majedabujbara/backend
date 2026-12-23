package com.university.backend.ingredient

import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/employee")
@PreAuthorize("hasRole('EMPLOYEE')")
class EmployeeIngredientController(
    private val employeeIngredientService: EmployeeIngredientService
) {

    // Read-only list of the active central ingredients
    @GetMapping("/ingredients")
    fun getCentralIngredients(): ResponseEntity<List<CentralIngredientResponse>> =
        ResponseEntity.ok(employeeIngredientService.getCentralIngredients())

    @GetMapping("/cafeterias/{cafeteriaId}/ingredients")
    fun getCafeteriaIngredients(@PathVariable cafeteriaId: Int): ResponseEntity<List<CafeteriaIngredientResponse>> =
        ResponseEntity.ok(employeeIngredientService.getCafeteriaIngredients(cafeteriaId))

    @GetMapping("/cafeterias/{cafeteriaId}/ingredients/history")
    fun getHistory(@PathVariable cafeteriaId: Int): ResponseEntity<List<IngredientMovementResponse>> =
        ResponseEntity.ok(employeeIngredientService.getHistory(cafeteriaId))

    // Moves a quantity from the central stock to this cafeteria
    @PostMapping("/cafeterias/{cafeteriaId}/ingredients")
    fun pullIngredient(
        @PathVariable cafeteriaId: Int,
        @Valid @RequestBody request: PullIngredientStockRequest
    ): ResponseEntity<PullIngredientStockResponse> =
        ResponseEntity.ok(employeeIngredientService.pullIngredientFromAdmin(cafeteriaId, request))

    @DeleteMapping("/cafeterias/{cafeteriaId}/ingredients/{ingredientId}")
    fun softDeleteCafeteriaIngredient(
        @PathVariable cafeteriaId: Int,
        @PathVariable ingredientId: Int
    ): ResponseEntity<CafeteriaIngredientResponse> =
        ResponseEntity.ok(employeeIngredientService.softDeleteCafeteriaIngredient(cafeteriaId, ingredientId))

    @PostMapping("/cafeterias/{cafeteriaId}/ingredients/{ingredientId}")
    fun restoreCafeteriaIngredient(
        @PathVariable cafeteriaId: Int,
        @PathVariable ingredientId: Int
    ): ResponseEntity<CafeteriaIngredientResponse> =
        ResponseEntity.ok(employeeIngredientService.restoreCafeteriaIngredient(cafeteriaId, ingredientId))
}
