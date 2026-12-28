package com.university.backend.order

import com.university.backend.exceptions.InsufficientStockException
import com.university.backend.ingredient.CafeteriaIngredient
import com.university.backend.ingredient.CafeteriaIngredientRepository
import com.university.backend.ingredient.IngredientMovementService
import com.university.backend.ingredient.IngredientMovementType
import com.university.backend.ingredient.IngredientStockUpdateRepository
import com.university.backend.ingredient.ItemIngredient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode


/** Takes ingredients out of a cafeteria for an order, and puts them back when it is cancelled. */
@Service
class OrderIngredientService(
    private val cafeteriaIngredientRepository: CafeteriaIngredientRepository,
    private val movementRepository: IngredientStockUpdateRepository,
    private val movementService: IngredientMovementService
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
            movementService.record(
                IngredientMovementType.ORDER_DEDUCTION, ingredient, order.cafeteria,
                balance.quantity, newQuantity, requireNotNull(order.customer.id), order
            )
            balance.quantity = newQuantity
        }
    }

    // Gives back what the order's saved deductions took, never what the recipe says today.
    // Each restored ingredient writes an ORDER_CANCEL_RESTORE movement in this same
    // transaction, so a failed cancellation writes nothing. Only ORDER_DEDUCTION
    // rows are restored (restore rows themselves are never re-restored).
    @Transactional(propagation = Propagation.MANDATORY)
    fun restore(order: Order) {
        val deductions = movementRepository.findAllByOrder_Id(requireNotNull(order.id) { "Order ID is missing" })
            .filter { it.movementType == IngredientMovementType.ORDER_DEDUCTION }
        if (deductions.isEmpty()) return

        val balances = lockBalances(order, deductions.map { requireNotNull(it.ingredient.id) })

        for (deduction in deductions) {
            val balance = balances[deduction.ingredient.id]
                ?: throw IllegalStateException("No cafeteria balance for ingredient ${deduction.ingredient.id}")
            val previousQuantity = balance.quantity
            val restored = deduction.unit.convertTo(
                deduction.previousQuantity - deduction.newQuantity,
                balance.ingredient.baseUnit
            )
            // Clamp at the column ceiling instead of blocking the cancellation:
            // the excess is discarded and recorded explicitly on the restore movement.
            val newQuantity = minOf(previousQuantity + restored, MAX_STOCK_QUANTITY)
            val discarded = previousQuantity + restored - newQuantity
            if (discarded > BigDecimal.ZERO) {
                log.warn(
                    "Discarding {} {} of {} on order cancellation restore: cafeteria stock ceiling reached",
                    discarded, balance.ingredient.baseUnit, balance.ingredient.name
                )
            }
            balance.quantity = newQuantity
            movementService.record(
                IngredientMovementType.ORDER_CANCEL_RESTORE, balance.ingredient, order.cafeteria,
                previousQuantity, balance.quantity, requireNotNull(order.customer.id), order,
                discarded
            )
        }
    }

    private companion object {
        // NUMERIC(14, 3): 11 integer digits and 3 decimal places
        val MAX_STOCK_QUANTITY = BigDecimal("99999999999.999")

        val log = LoggerFactory.getLogger(OrderIngredientService::class.java)
    }

    private fun lockBalances(order: Order, ingredientIds: Collection<Int>): Map<Int?, CafeteriaIngredient> =
        cafeteriaIngredientRepository
            .findAllForUpdate(requireNotNull(order.cafeteria.cafeteriaId), ingredientIds)
            .associateBy { it.ingredient.id }
}
