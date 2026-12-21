package com.university.backend.ingredient

import com.university.backend.cafeteria.CafeteriaRepository
import org.springframework.http.HttpStatus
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
    private val cafeteriaRepository: CafeteriaRepository
) {

    @Transactional(readOnly = true)
    fun getCafeteriaIngredients(
        cafeteriaId: Int,
        authenticatedUserId: Long?,
        authenticatedRole: String?,
        userCafeteriaId: Int?
    ): List<CafeteriaIngredientResponse> {
        authorizeEmployeeForCafeteria(
            cafeteriaId = cafeteriaId,
            authenticatedUserId = authenticatedUserId,
            authenticatedRole = authenticatedRole,
            userCafeteriaId = userCafeteriaId
        )

        return cafeteriaIngredientRepository.findAllByCafeteriaId(cafeteriaId)
            .map { ci ->
                CafeteriaIngredientResponse(
                    cafeteriaIngredientId = ci.id,
                    cafeteriaId = cafeteriaId,
                    ingredientId = ci.ingredient.id ?: 0,
                    ingredientName = ci.ingredient.name,
                    baseUnit = ci.ingredient.baseUnit,
                    quantity = ci.quantity,
                    active = ci.active,
                    deletedAt = ci.deletedAt
                )
            }
    }

    @Transactional
    fun pullIngredientFromAdmin(
        cafeteriaId: Int,
        request: PullIngredientStockRequest,
        authenticatedUserId: Long?,
        authenticatedRole: String?,
        userCafeteriaId: Int?
    ): PullIngredientStockResponse {
        authorizeEmployeeForCafeteria(
            cafeteriaId = cafeteriaId,
            authenticatedUserId = authenticatedUserId,
            authenticatedRole = authenticatedRole,
            userCafeteriaId = userCafeteriaId
        )

        if (request.quantity <= BigDecimal.ZERO) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Quantity must be greater than zero"
            )
        }

        val cafeteria = cafeteriaRepository.findById(cafeteriaId)
            .orElseThrow {
                ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")
            }

        val adminIngredient = ingredientRepository.findByIdForUpdate(request.ingredientId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found")

        if (!adminIngredient.active || adminIngredient.deletedAt != null) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ingredient is not active in admin catalog"
            )
        }

        if (adminIngredient.stockQuantity < request.quantity) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Requested quantity exceeds available admin stock"
            )
        }

        val adminPrevious = adminIngredient.stockQuantity
        val adminNew = adminPrevious.subtract(request.quantity)
        if (adminNew < BigDecimal.ZERO) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Admin stock cannot be negative")
        }
        adminIngredient.stockQuantity = adminNew

        val cafeteriaIngredient = cafeteriaIngredientRepository
            .findByCafeteriaIdAndIngredientIdForUpdate(cafeteriaId, request.ingredientId)
            ?: CafeteriaIngredient().apply {
                this.cafeteria = cafeteria
                this.ingredient = adminIngredient
                this.quantity = BigDecimal.ZERO
            }

        val cafeteriaPrevious = cafeteriaIngredient.quantity
        val cafeteriaNew = cafeteriaPrevious.add(request.quantity)
        if (cafeteriaNew < BigDecimal.ZERO) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Cafeteria stock cannot be negative")
        }

        cafeteriaIngredient.quantity = cafeteriaNew
        cafeteriaIngredient.active = true
        cafeteriaIngredient.deletedAt = null

        val savedCafeteriaIngredient = cafeteriaIngredientRepository.save(cafeteriaIngredient)

        // TODO (Task 04 - Zaid): Record two INGREDIENT_STOCK_UPDATES entries in this same TX:
        // 1) Admin deduction (employeeId = authenticatedUserId, unit = adminIngredient.baseUnit)
        // 2) Cafeteria addition (cafeteriaId = cafeteriaId, employeeId = authenticatedUserId, unit = adminIngredient.baseUnit)

        return PullIngredientStockResponse(
            cafeteriaId = cafeteriaId,
            ingredientId = adminIngredient.id ?: request.ingredientId,
            ingredientName = adminIngredient.name,
            unit = adminIngredient.baseUnit,
            pulledQuantity = request.quantity,
            adminPreviousQuantity = adminPrevious,
            adminNewQuantity = adminNew,
            cafeteriaPreviousQuantity = cafeteriaPrevious,
            cafeteriaNewQuantity = cafeteriaNew,
            active = savedCafeteriaIngredient.active,
            deletedAt = savedCafeteriaIngredient.deletedAt
        )
    }

    @Transactional
    fun softDeleteCafeteriaIngredient(
        cafeteriaId: Int,
        ingredientId: Int,
        authenticatedUserId: Long?,
        authenticatedRole: String?,
        userCafeteriaId: Int?
    ): CafeteriaIngredientResponse {
        authorizeEmployeeForCafeteria(
            cafeteriaId = cafeteriaId,
            authenticatedUserId = authenticatedUserId,
            authenticatedRole = authenticatedRole,
            userCafeteriaId = userCafeteriaId
        )

        val cafeteriaIngredient = cafeteriaIngredientRepository
            .findByCafeteriaIdAndIngredientIdForUpdate(cafeteriaId, ingredientId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Cafeteria ingredient record not found"
            )

        if (itemIngredientRepository.existsLinkedItemInCafeteria(cafeteriaId, ingredientId)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot disable ingredient because it is linked to an item recipe in this cafeteria"
            )
        }

        cafeteriaIngredient.active = false
        cafeteriaIngredient.deletedAt = LocalDateTime.now()

        val saved = cafeteriaIngredientRepository.save(cafeteriaIngredient)
        return saved.toResponse(cafeteriaId)
    }

    @Transactional
    fun restoreCafeteriaIngredient(
        cafeteriaId: Int,
        ingredientId: Int,
        authenticatedUserId: Long?,
        authenticatedRole: String?,
        userCafeteriaId: Int?
    ): CafeteriaIngredientResponse {
        authorizeEmployeeForCafeteria(
            cafeteriaId = cafeteriaId,
            authenticatedUserId = authenticatedUserId,
            authenticatedRole = authenticatedRole,
            userCafeteriaId = userCafeteriaId
        )

        val cafeteriaIngredient = cafeteriaIngredientRepository
            .findByCafeteriaIdAndIngredientIdForUpdate(cafeteriaId, ingredientId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Cafeteria ingredient record not found"
            )

        cafeteriaIngredient.active = true
        cafeteriaIngredient.deletedAt = null

        val saved = cafeteriaIngredientRepository.save(cafeteriaIngredient)
        return saved.toResponse(cafeteriaId)
    }

    private fun authorizeEmployeeForCafeteria(
        cafeteriaId: Int,
        authenticatedUserId: Long?,
        authenticatedRole: String?,
        userCafeteriaId: Int?
    ): Long {
        if (authenticatedUserId == null) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }
        if (authenticatedRole != "EMPLOYEE") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Employee role required")
        }
        if (userCafeteriaId == null || userCafeteriaId != cafeteriaId) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied for this cafeteria"
            )
        }
        return authenticatedUserId
    }

    private fun CafeteriaIngredient.toResponse(cafeteriaId: Int) = CafeteriaIngredientResponse(
        cafeteriaIngredientId = id,
        cafeteriaId = cafeteriaId,
        ingredientId = ingredient.id ?: 0,
        ingredientName = ingredient.name,
        baseUnit = ingredient.baseUnit,
        quantity = quantity,
        active = active,
        deletedAt = deletedAt
    )
}