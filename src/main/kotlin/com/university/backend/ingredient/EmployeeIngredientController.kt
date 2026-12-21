package com.university.backend.ingredient.controller

import com.university.backend.ingredient.CafeteriaIngredientResponse
import com.university.backend.ingredient.EmployeeIngredientService
import com.university.backend.ingredient.PullIngredientStockRequest
import com.university.backend.ingredient.PullIngredientStockResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/employee/cafeterias/{cafeteriaId}/ingredients")
class EmployeeIngredientController(
    private val employeeIngredientService: EmployeeIngredientService
) {

    @GetMapping
    fun getCafeteriaIngredients(
        @PathVariable cafeteriaId: Int,
        authentication: Authentication?
    ): ResponseEntity<List<CafeteriaIngredientResponse>> {
        val principal = extractEmployeeAuth(authentication)
        val response = employeeIngredientService.getCafeteriaIngredients(
            cafeteriaId = cafeteriaId,
            authenticatedUserId = principal.userId,
            authenticatedRole = principal.role,
            userCafeteriaId = principal.cafeteriaId
        )
        return ResponseEntity.ok(response)
    }

    @PostMapping
    fun pullOrRestoreIngredient(
        @PathVariable cafeteriaId: Int,
        @RequestBody request: PullIngredientStockRequest,
        authentication: Authentication?
    ): ResponseEntity<PullIngredientStockResponse> {
        val principal = extractEmployeeAuth(authentication)
        val response = employeeIngredientService.pullIngredientFromAdmin(
            cafeteriaId = cafeteriaId,
            request = request,
            authenticatedUserId = principal.userId,
            authenticatedRole = principal.role,
            userCafeteriaId = principal.cafeteriaId
        )
        return ResponseEntity.ok(response)
    }

    @DeleteMapping("/{ingredientId}")
    fun softDeleteCafeteriaIngredient(
        @PathVariable cafeteriaId: Int,
        @PathVariable ingredientId: Int,
        authentication: Authentication?
    ): ResponseEntity<CafeteriaIngredientResponse> {
        val principal = extractEmployeeAuth(authentication)
        val response = employeeIngredientService.softDeleteCafeteriaIngredient(
            cafeteriaId = cafeteriaId,
            ingredientId = ingredientId,
            authenticatedUserId = principal.userId,
            authenticatedRole = principal.role,
            userCafeteriaId = principal.cafeteriaId
        )
        return ResponseEntity.ok(response)
    }

    @PostMapping("/{ingredientId}")
    fun restoreCafeteriaIngredient(
        @PathVariable cafeteriaId: Int,
        @PathVariable ingredientId: Int,
        authentication: Authentication?
    ): ResponseEntity<CafeteriaIngredientResponse> {
        val principal = extractEmployeeAuth(authentication)
        val response = employeeIngredientService.restoreCafeteriaIngredient(
            cafeteriaId = cafeteriaId,
            ingredientId = ingredientId,
            authenticatedUserId = principal.userId,
            authenticatedRole = principal.role,
            userCafeteriaId = principal.cafeteriaId
        )
        return ResponseEntity.ok(response)
    }

    private data class EmployeeAuthContext(
        val userId: Long?,
        val role: String?,
        val cafeteriaId: Int?
    )

    private fun extractEmployeeAuth(authentication: Authentication?): EmployeeAuthContext {
        if (authentication == null || !authentication.isAuthenticated) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }

        val role = authentication.authorities
            .firstOrNull()
            ?.authority
            ?.removePrefix("ROLE_")

        val detailsMap = authentication.details as? Map<*, *>
        val userId = (detailsMap?.get("userId") as? Number)?.toLong()
            ?: authentication.name.toLongOrNull()
        val cafeteriaId = (detailsMap?.get("cafeteriaId") as? Number)?.toInt()

        return EmployeeAuthContext(
            userId = userId,
            role = role,
            cafeteriaId = cafeteriaId
        )
    }
}