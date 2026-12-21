package com.university.backend.order

import com.university.backend.exceptions.InsufficientStockException
import com.university.backend.ingredient.CafeteriaIngredient
import com.university.backend.ingredient.CafeteriaIngredientRepository
import com.university.backend.ingredient.IngredientStockUpdate
import com.university.backend.ingredient.IngredientStockUpdateRepository
import com.university.backend.ingredient.ItemIngredient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode

const val ORDER_DEDUCTION = "ORDER_DEDUCTION"

/** Takes ingredients out of a cafeteria for an order, and puts them back when it is cancelled. */
@Service
class OrderIngredientService(
    private val cafeteriaIngredientRepository: CafeteriaIngredientRepository,
    private val movementRepository: IngredientStockUpdateRepository
) {

    // usedIngredients: each recipe row the order uses, with how many portions use it.
    // MANDATORY: always part of the order's own transaction, so everything saves or nothing does.
    @Transactional(propagation = Propagation.MANDATORY)
    fun deduct(order: Order, usedIngredients: List<Pair<ItemIngredient, Int>>) {
        if (usedIngredients.isEmpty()) return

        // Convert to the ingredient's base unit and add up everything the whole order needs
        val rowsByIngredient = usedIngredients.groupBy { (row, _) -> row.id.ingredientId }
        val balances = lockBalances(order, rowsByIngredient.keys)

        for ((ingredientId, rows) in rowsByIngredient.toSortedMap()) {
            val ingredient = rows.first().first.ingredient
            val required = rows
                .fold(BigDecimal.ZERO) { sum, (row, portions) ->
                    sum + row.unit.convertTo(
                        row.quantityRequired * BigDecimal(portions),
                        ingredient.baseUnit
                    )
                }
                // Balances keep 3 decimals (1 g / 1 ml). Round up once, on the order's total.
                .setScale(3, RoundingMode.UP)

            val balance = balances[ingredientId]
            if (balance == null || !balance.active || balance.quantity < required) {
                throw InsufficientStockException(ingredient.name)
            }

            val newQuantity = balance.quantity - required
            movementRepository.save(IngredientStockUpdate().apply {
                this.order = order
                this.employee = order.customer
                this.ingredient = ingredient
                this.cafeteria = order.cafeteria
                this.movementType = ORDER_DEDUCTION
                this.previousQuantity = balance.quantity
                this.newQuantity = newQuantity
                this.unit = ingredient.baseUnit
            })
            balance.quantity = newQuantity
        }
    }

    // Gives back what the order's saved deductions took, never what the recipe says today.
    // No history row is added for a cancellation.
    @Transactional(propagation = Propagation.MANDATORY)
    fun restore(order: Order) {
        val deductions = movementRepository.findAllByOrder_Id(requireNotNull(order.id) { "Order ID is missing" })
        if (deductions.isEmpty()) return

        val balances = lockBalances(order, deductions.map { requireNotNull(it.ingredient.id) })

        for (deduction in deductions) {
            val balance = balances[deduction.ingredient.id]
                ?: throw IllegalStateException("No cafeteria balance for ingredient ${deduction.ingredient.id}")
            balance.quantity += deduction.unit.convertTo(
                deduction.previousQuantity - deduction.newQuantity,
                balance.ingredient.baseUnit
            )
        }
    }

    private fun lockBalances(order: Order, ingredientIds: Collection<Int>): Map<Int?, CafeteriaIngredient> =
        cafeteriaIngredientRepository
            .findAllForUpdate(requireNotNull(order.cafeteria.cafeteriaId), ingredientIds)
            .associateBy { it.ingredient.id }
}
