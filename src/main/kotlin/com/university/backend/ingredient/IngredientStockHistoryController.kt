package com.university.backend.ingredient

import com.university.backend.ingredient.dto.IngredientStockUpdateResponse
import org.springframework.data.domain.Page
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

@RestController
class IngredientStockHistoryController(
    private val queryService: IngredientStockHistoryQueryService
) {
    @GetMapping("/api/admin/ingredient-stock-updates/page")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAdminHistory(
        @RequestParam(required = false) ingredientId: Int?,
        @RequestParam(required = false) movementType: String?,
        @RequestParam(required = false) actorId: Long?,
        @RequestParam(required = false) cafeteriaId: Int?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: LocalDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: LocalDateTime?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<Page<IngredientStockUpdateResponse>> = ResponseEntity.ok(
        queryService.getAdminHistory(ingredientId, movementType, actorId, cafeteriaId, from, to, page, size)
    )

    @GetMapping("/api/employee/cafeterias/{cafeteriaId}/ingredient-stock-updates/page")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun getEmployeeHistory(
        @PathVariable cafeteriaId: Int,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<Page<IngredientStockUpdateResponse>> = ResponseEntity.ok(
        queryService.getEmployeeHistory(cafeteriaId, page, size)
    )
}
