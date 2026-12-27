package com.university.backend.ingredient

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime

/**
 * Custom fragment for [IngredientStockUpdateRepository]: the filtered, paged history
 * query. Implemented with the Criteria API (see IngredientStockUpdateRepositoryImpl)
 * so that absent filters never reach PostgreSQL as untyped null parameters.
 */
interface IngredientStockUpdateRepositoryCustom {

    fun findHistory(
        ingredientId: Int?,
        movementType: IngredientMovementType?,
        actorId: Long?,
        cafeteriaId: Int?,
        from: LocalDateTime?,
        to: LocalDateTime?,
        pageable: Pageable
    ): Page<IngredientStockUpdate>
}
