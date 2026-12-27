package com.university.backend.ingredient

import com.university.backend.security.CurrentUserProvider
import com.university.backend.ingredient.dto.IngredientStockUpdateResponse
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class IngredientStockHistoryQueryService(
    private val repository: IngredientStockUpdateRepository,
    private val currentUserProvider: CurrentUserProvider
) {
    @Transactional(readOnly = true)
    fun getAdminHistory(
        ingredientId: Int?,
        movementType: String?,
        actorId: Long?,
        cafeteriaId: Int?,
        from: LocalDateTime?,
        to: LocalDateTime?,
        page: Int,
        size: Int
    ): Page<IngredientStockUpdateResponse> {
        validateFilters(ingredientId, actorId, cafeteriaId, from, to, page, size)
        movementType?.let {
            require(IngredientStockMovementType.entries.any { type -> type.name == it }) {
                "Unsupported movement type"
            }
        }
        val movementTypeFilter = movementType?.let { IngredientStockMovementType.valueOf(it).toMovementType() }
        return repository.findHistory(
            ingredientId, movementTypeFilter, actorId, cafeteriaId, from, to,
            PageRequest.of(page, size)
        ).map(IngredientStockUpdateResponse::from)
    }

    @Transactional(readOnly = true)
    fun getEmployeeHistory(
        requestedCafeteriaId: Int,
        page: Int,
        size: Int
    ): Page<IngredientStockUpdateResponse> {
        require(requestedCafeteriaId > 0) { "Cafeteria ID must be positive" }
        if (!currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true)) {
            throw AccessDeniedException("Only employees can view ingredient stock history")
        }
        val assignedCafeteriaId = currentUserProvider.requireCafeteriaId()
        if (requestedCafeteriaId != assignedCafeteriaId) {
            throw AccessDeniedException("Access denied to this cafeteria's ingredient stock history")
        }
        validateFilters(null, null, null, null, null, page, size)
        return repository.findHistory(
            null, null, null, assignedCafeteriaId, null, null,
            PageRequest.of(page, size)
        ).map(IngredientStockUpdateResponse::from)
    }

    private fun validateFilters(
        ingredientId: Int?, actorId: Long?, cafeteriaId: Int?,
        from: LocalDateTime?, to: LocalDateTime?, page: Int, size: Int
    ) {
        require(ingredientId == null || ingredientId > 0) { "Ingredient ID must be positive" }
        require(actorId == null || actorId > 0) { "Actor ID must be positive" }
        require(cafeteriaId == null || cafeteriaId > 0) { "Cafeteria ID must be positive" }
        require(from == null || to == null || !from.isAfter(to)) { "from must not be after to" }
        require(page >= 0) { "Page must not be negative" }
        require(size in 1..100) { "Page size must be between 1 and 100" }
        require(page.toLong() * size <= Int.MAX_VALUE) { "Requested page offset is too large" }
    }
}
