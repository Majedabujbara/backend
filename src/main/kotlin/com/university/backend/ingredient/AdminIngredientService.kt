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
            this.buyPrice = request.buyPrice
            this.baseUnit = request.baseUnit
        })
        addToCentralStock(ingredient, request.stockQuantity)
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
        ingredient.buyPrice = request.buyPrice
        ingredient.baseUnit = request.baseUnit
        addToCentralStock(ingredient, request.quantityToAdd)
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

    // The admin can only add. The central stock goes down only when a cafeteria takes from it.
    private fun addToCentralStock(ingredient: Ingredient, quantityToAdd: BigDecimal) {
        if (quantityToAdd.signum() == 0) return

        val previous = ingredient.stockQuantity
        val newQuantity = previous + quantityToAdd
        if (newQuantity > MAX_STOCK_QUANTITY) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Central stock quantity cannot exceed $MAX_STOCK_QUANTITY"
            )
        }
        ingredient.stockQuantity = newQuantity
        movementService.record(
            IngredientMovementType.CENTRAL_ADJUSTMENT, ingredient, null, previous, newQuantity, currentUserProvider.userId
        )
    }

    private companion object {
        // NUMERIC(14, 3): 11 integer digits and 3 decimal places
        val MAX_STOCK_QUANTITY = BigDecimal("99999999999.999")
    }

    private fun isBaseUnitLocked(ingredientId: Int): Boolean =
        itemIngredientRepository.existsByIngredientId(ingredientId) ||
                movementRepository.existsByIngredient_Id(ingredientId)

    // Names stay unique even for deleted ingredients, as in the database
    private fun requireNameIsFree(name: String, ownId: Int?) {
        ingredientRepository.lockName(name)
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
