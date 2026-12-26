package com.university.backend.ingredient

import com.university.backend.security.CurrentUserProvider
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDateTime

@Service
class AdminIngredientService(
    private val ingredientRepository: IngredientRepository,
    private val itemIngredientRepository: ItemIngredientRepository,
    private val movementRepository: IngredientStockUpdateRepository,
    private val movementService: IngredientMovementService,
    private val currentUserProvider: CurrentUserProvider
) {

    @Transactional(readOnly = true)
    fun getIngredients(includeDeleted: Boolean): List<IngredientResponse> {
        val ingredients = if (includeDeleted) {
            ingredientRepository.findAllByOrderByNameAsc()
        } else {
            ingredientRepository.findAllByActiveTrueOrderByNameAsc()
        }
        return ingredients.map(IngredientResponse::from)
    }

    @Transactional
    fun createIngredient(request: CreateIngredientRequest): IngredientResponse {
        val name = request.name.trim()
        requireNameIsFree(name, ownId = null)

        val ingredient = ingredientRepository.save(Ingredient().apply {
            this.name = name
            this.unitPrice = request.unitPrice
            this.baseUnit = request.baseUnit
        })
        setCentralStock(ingredient, request.stockQuantity)
        return IngredientResponse.from(ingredient)
    }

    @Transactional
    fun updateIngredient(ingredientId: Int, request: UpdateIngredientRequest): IngredientResponse {
        val ingredient = findActiveForUpdate(ingredientId)
        val name = request.name.trim()
        requireNameIsFree(name, ownId = ingredientId)

        // Saved quantities would change their meaning (5 KG would become 5 G)
        if (request.baseUnit != ingredient.baseUnit && isBaseUnitLocked(ingredientId)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "The base unit of ${ingredient.name} cannot change because a recipe or a stock movement uses it"
            )
        }

        ingredient.name = name
        ingredient.unitPrice = request.unitPrice
        ingredient.baseUnit = request.baseUnit
        request.stockQuantity?.let { setCentralStock(ingredient, it) }
        return IngredientResponse.from(ingredient)
    }

    @Transactional
    fun softDeleteIngredient(ingredientId: Int) {
        val ingredient = findActiveForUpdate(ingredientId)

        val items = itemIngredientRepository.findActiveItemNamesUsing(ingredientId)
        if (items.isNotEmpty()) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "${ingredient.name} cannot be deleted because these active items use it: ${items.joinToString()}"
            )
        }

        ingredient.active = false
        ingredient.deletedAt = LocalDateTime.now()
    }

    @Transactional
    fun restoreIngredient(ingredientId: Int): IngredientResponse {
        val ingredient = findForUpdate(ingredientId)
        ingredient.active = true
        ingredient.deletedAt = null
        return IngredientResponse.from(ingredient)
    }

    private fun setCentralStock(ingredient: Ingredient, newQuantity: BigDecimal) {
        val previous = ingredient.stockQuantity
        if (newQuantity.compareTo(previous) == 0) return

        ingredient.stockQuantity = newQuantity
        movementService.record(
            IngredientMovementType.CENTRAL_ADJUSTMENT, ingredient, null, previous, newQuantity, currentUserProvider.userId
        )
    }

    private fun isBaseUnitLocked(ingredientId: Int): Boolean =
        itemIngredientRepository.existsByIngredientId(ingredientId) ||
                movementRepository.existsByIngredient_Id(ingredientId)

    // Names stay unique even for deleted ingredients, as in the database
    private fun requireNameIsFree(name: String, ownId: Int?) {
        val existing = ingredientRepository.findFirstByNameIgnoreCase(name) ?: return
        if (existing.id == ownId) return
        throw ResponseStatusException(
            HttpStatus.CONFLICT,
            if (existing.active) "Ingredient '$name' already exists"
            else "Ingredient '$name' was deleted. Restore it instead of creating it again"
        )
    }

    private fun findActiveForUpdate(ingredientId: Int): Ingredient {
        val ingredient = findForUpdate(ingredientId)
        if (!ingredient.active) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Active ingredient not found with id: $ingredientId")
        }
        return ingredient
    }

    private fun findForUpdate(ingredientId: Int): Ingredient =
        ingredientRepository.findByIdForUpdate(ingredientId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found with id: $ingredientId")
}
