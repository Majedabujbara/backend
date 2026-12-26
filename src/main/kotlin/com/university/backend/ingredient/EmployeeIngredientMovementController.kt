package com.university.backend.ingredient

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

// Read-only audit adapter scoped to the employee's own cafeteria (same data
// as GET .../ingredients/history, with filters). movementType is canonical.
@RestController
@RequestMapping("/api/employee/cafeterias/{cafeteriaId}/ingredient-stock-updates")
@PreAuthorize("hasRole('EMPLOYEE')")
class EmployeeIngredientMovementController(
    private val employeeIngredientService: EmployeeIngredientService
) {
    @GetMapping
    fun getHistory(
        @PathVariable cafeteriaId: Int,
        @RequestParam(required = false) ingredientId: Int?,
        @RequestParam(required = false) movementType: IngredientMovementType?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: LocalDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: LocalDateTime?
    ): ResponseEntity<List<IngredientMovementResponse>> =
        ResponseEntity.ok(
            employeeIngredientService.getFilteredHistory(cafeteriaId, ingredientId, movementType, from, to)
        )
}
