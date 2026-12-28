package com.university.backend.ingredient

import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.security.CurrentUserProvider
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDateTime

@Service
class EmployeeIngredientService(
    private val ingredientRepository: IngredientRepository,
    private val cafeteriaIngredientRepository: CafeteriaIngredientRepository,
    private val itemIngredientRepository: ItemIngredientRepository,
    private val cafeteriaRepository: CafeteriaRepository,
    private val movementService: IngredientMovementService,
    private val currentUserProvider: CurrentUserProvider
) {

    // What the admin has available, so the employee can choose what to pull
    @Transactional(readOnly = true)
    fun getCentralIngredients(): List<CentralIngredientResponse> =
        ingredientRepository.findAllByActiveTrueOrderByNameAsc().map {
            CentralIngredientResponse(requireNotNull(it.id), it.name, it.baseUnit, it.stockQuantity)
        }

    @Transactional(readOnly = true)
    fun getCafeteriaIngredients(cafeteriaId: Int): List<CafeteriaIngredientResponse> {
        requireOwnCafeteria(cafeteriaId)
        return cafeteriaIngredientRepository.findAllByCafeteriaId(cafeteriaId).map { it.toResponse(cafeteriaId) }
    }

    @Transactional(readOnly = true)
    fun getHistory(cafeteriaId: Int): List<IngredientMovementResponse> {
        requireOwnCafeteria(cafeteriaId)
        return movementService.getCafeteriaHistory(cafeteriaId)
    }

    @Transactional(readOnly = true)
    fun getFilteredHistory(
        cafeteriaId: Int,
        ingredientId: Int?,
        movementType: IngredientMovementType?,
        from: LocalDateTime?,
        to: LocalDateTime?
    ): List<IngredientMovementResponse> {
        requireOwnCafeteria(cafeteriaId)
        return movementService.getFilteredHistory(cafeteriaId, ingredientId, movementType, from, to)
    }

    // One transaction: both balances and both movements are saved, or nothing is
    @Transactional
    fun pullIngredientFromAdmin(cafeteriaId: Int, request: PullIngredientStockRequest): PullIngredientStockResponse {
        requireOwnCafeteria(cafeteriaId)

        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found") }

        // Locking the central row makes transfers of the same ingredient wait for each other
        val central = findCentralForUpdate(request.ingredientId)
        if (!central.active) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "${central.name} is not active in the central stock")
        }
        if (central.stockQuantity < request.quantity) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Not enough ${central.name} in the central stock")
        }

        val local = cafeteriaIngredientRepository
            .findByCafeteriaIdAndIngredientIdForUpdate(cafeteriaId, request.ingredientId)
            ?: CafeteriaIngredient().apply {
                this.cafeteria = cafeteria
                this.ingredient = central
            }

        val centralPrevious = central.stockQuantity
        val localPrevious = local.quantity
        val newLocalQuantity = localPrevious + request.quantity
        if (newLocalQuantity > MAX_STOCK_QUANTITY) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cafeteria stock quantity cannot exceed $MAX_STOCK_QUANTITY"
            )
        }
        central.stockQuantity = centralPrevious - request.quantity
        local.quantity = newLocalQuantity
        local.active = true
        local.deletedAt = null
        cafeteriaIngredientRepository.save(local)

        val userId = currentUserProvider.userId
        movementService.record(
            IngredientMovementType.TRANSFER_OUT, central, null, centralPrevious, central.stockQuantity, userId
        )
        movementService.record(
            IngredientMovementType.TRANSFER_IN, central, cafeteria, localPrevious, local.quantity, userId
        )

        return PullIngredientStockResponse(
            cafeteriaId = cafeteriaId,
            ingredientId = request.ingredientId,
            ingredientName = central.name,
            unit = central.baseUnit,
            pulledQuantity = request.quantity,
            adminPreviousQuantity = centralPrevious,
            adminNewQuantity = central.stockQuantity,
            cafeteriaPreviousQuantity = localPrevious,
            cafeteriaNewQuantity = local.quantity,
            active = local.active,
            deletedAt = local.deletedAt
        )
    }

    // Hides the ingredient in this cafeteria only. Its quantity stays in the record.
    @Transactional
    fun softDeleteCafeteriaIngredient(cafeteriaId: Int, ingredientId: Int): CafeteriaIngredientResponse {
        requireOwnCafeteria(cafeteriaId)
        findCentralForUpdate(ingredientId) // recipe changes lock the same row, so the check below stays true
        val local = findLocalForUpdate(cafeteriaId, ingredientId)
        if (!local.active) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient is already deleted in this cafeteria")
        }

        val items = itemIngredientRepository.findOfferedItemNamesUsing(cafeteriaId, ingredientId)
        if (items.isNotEmpty()) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "${local.ingredient.name} cannot be deleted because this cafeteria offers items that use it: ${items.joinToString()}"
            )
        }

        local.active = false
        local.deletedAt = LocalDateTime.now()
        return local.toResponse(cafeteriaId)
    }

    @Transactional
    fun restoreCafeteriaIngredient(cafeteriaId: Int, ingredientId: Int): CafeteriaIngredientResponse {
        requireOwnCafeteria(cafeteriaId)
        val central = findCentralForUpdate(ingredientId)
        val local = findLocalForUpdate(cafeteriaId, ingredientId)
        if (!central.active) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "${central.name} was deleted by the admin")
        }

        local.active = true
        local.deletedAt = null
        return local.toResponse(cafeteriaId)
    }

    private fun requireOwnCafeteria(cafeteriaId: Int) {
        if (currentUserProvider.requireCafeteriaId() != cafeteriaId) {
            throw AccessDeniedException("You can only manage your own cafeteria")
        }
    }

    private companion object {
        // NUMERIC(14, 3): 11 integer digits and 3 decimal places
        val MAX_STOCK_QUANTITY = BigDecimal("99999999999.999")
    }

    private fun findCentralForUpdate(ingredientId: Int): Ingredient =
        ingredientRepository.findByIdForUpdate(ingredientId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found")

    private fun findLocalForUpdate(cafeteriaId: Int, ingredientId: Int): CafeteriaIngredient =
        cafeteriaIngredientRepository.findByCafeteriaIdAndIngredientIdForUpdate(cafeteriaId, ingredientId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found in this cafeteria")

    private fun CafeteriaIngredient.toResponse(cafeteriaId: Int) = CafeteriaIngredientResponse(
        cafeteriaIngredientId = id,
        cafeteriaId = cafeteriaId,
        ingredientId = requireNotNull(ingredient.id),
        ingredientName = ingredient.name,
        baseUnit = ingredient.baseUnit,
        quantity = quantity,
        active = active,
        deletedAt = deletedAt
    )
}
