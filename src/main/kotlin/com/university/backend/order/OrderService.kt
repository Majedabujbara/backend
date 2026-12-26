package com.university.backend.order

import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.ingredient.ItemIngredient
import com.university.backend.ingredient.ItemIngredientRepository
import com.university.backend.ingredient.OrderItemRemovedIngredient
import com.university.backend.order.dto.CreateOrderItemRequest
import com.university.backend.order.dto.CreateOrderRequest
import com.university.backend.order.dto.OrderItemResponse
import com.university.backend.order.dto.OrderResponse
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.stock.Stock
import com.university.backend.stock.StockRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

@Service
class OrderService(
    private val orderRepository: OrderRepository,
    private val orderStockService: OrderStockService,
    private val cafeteriaRepository: CafeteriaRepository,
    private val personRepository: PersonRepository,
    private val currentUserProvider: CurrentUserProvider,
    private val orderCancellationService: OrderCancellationService,
    private val orderIngredientService: OrderIngredientService,
    private val itemIngredientRepository: ItemIngredientRepository,
    private val stockRepository: StockRepository
) {

    // Create a new order
    @Transactional
    fun createOrder(request: CreateOrderRequest): OrderResponse {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can create orders"
            )
        }

        val customer = personRepository
            .findByIdAndDeletedAtIsNullForShare(currentUserProvider.userId)
            .orElseThrow {
                ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found"
                )
            }

        val cafeteria = cafeteriaRepository
            .findActiveByIdForOrder(request.cafeteriaId)
            .orElseThrow {
                ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cafeteria not found"
                )
            }

        // Paused cafeterias stay visible but reject new orders (existing
        // pending/accepted orders are unaffected). The READ lock above makes
        // this check race-safe against a concurrent pause.
        if (cafeteria.pausedAt != null) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cafeteria is paused and not accepting new orders"
            )
        }

        // Same item with the same removals becomes one line; different removals stay separate lines
        val lines = request.items
            .groupBy { it.itemId to it.removedIngredientIds.toSet() }
            .map { (key, items) -> OrderLine(key.first, key.second, totalQuantity(items)) }

        val recipes = itemIngredientRepository
            .findRecipes(lines.map { it.itemId }.toSet())
            .groupBy { it.id.itemId }
        lines.forEach { validateRemovals(it, recipes[it.itemId].orEmpty()) }

        val (recipeLines, readyMadeLines) = lines.partition { it.itemId in recipes }
        val stocks = findRecipeItemStocks(request.cafeteriaId, recipeLines) +
                deductReadyMadeStock(request.cafeteriaId, readyMadeLines)

        val order = Order().apply {
            this.customer = customer
            this.cafeteria = cafeteria
            this.status = OrderStatus.PENDING
        }

        for (line in lines) {
            val stock = stocks.getValue(line.itemId)
            val item = stock.item
                ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found")

            // Name, price and removed ingredients are copied, so later changes never alter this order
            val orderItem = OrderItem().apply {
                this.order = order
                this.stock = stock
                this.itemName = item.name
                this.unitPrice = item.price
                this.quantity = line.quantity
                this.recipeBased = line.itemId in recipes
            }
            recipes[line.itemId].orEmpty()
                .filter { it.id.ingredientId in line.removedIngredientIds }
                .forEach { row ->
                    orderItem.removedIngredients.add(OrderItemRemovedIngredient().apply {
                        this.orderItem = orderItem
                        this.ingredient = row.ingredient
                        this.ingredientName = row.ingredient.name
                    })
                }
            order.items.add(orderItem)
        }

        // Removing an ingredient does not change the price
        order.totalPrice = order.items.fold(BigDecimal.ZERO) { sum, item ->
            sum + item.unitPrice * BigDecimal(item.quantity)
        }

        // Saved first because the ingredient movements need the order id.
        // If an ingredient is short, the exception rolls the whole order back.
        val savedOrder = orderRepository.save(order)

        orderIngredientService.deduct(
            savedOrder,
            recipeLines.flatMap { line ->
                recipes.getValue(line.itemId)
                    .filter { it.id.ingredientId !in line.removedIngredientIds }
                    .map { it to line.quantity }
            }
        )

        return toOrderResponse(savedOrder)
    }

    private data class OrderLine(
        val itemId: Int,
        val removedIngredientIds: Set<Int>,
        val quantity: Int
    )

    private fun totalQuantity(items: List<CreateOrderItemRequest>): Int {
        val total = items.sumOf { it.quantity.toLong() }
        if (total > Int.MAX_VALUE) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Requested quantity is too large")
        }
        return total.toInt()
    }

    private fun validateRemovals(line: OrderLine, recipe: List<ItemIngredient>) {
        for (ingredientId in line.removedIngredientIds) {
            val row = recipe.find { it.id.ingredientId == ingredientId }
                ?: throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingredient $ingredientId is not part of item ${line.itemId}"
                )
            if (!row.removable) {
                throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "${row.ingredient.name} is required and cannot be removed"
                )
            }
        }
    }

    // Recipe-based items use their stock row only as "offered by this cafeteria"; its quantity is ignored
    private fun findRecipeItemStocks(cafeteriaId: Int, lines: List<OrderLine>): Map<Int, Stock> {
        if (lines.isEmpty()) return emptyMap()

        val offered = stockRepository
            .findOfferedItems(cafeteriaId, lines.map { it.itemId }.toSet())
            .associateBy { requireNotNull(it.item?.itemId) }

        lines.firstOrNull { it.itemId !in offered }?.let {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Item ${it.itemId} is not offered by this cafeteria"
            )
        }
        return offered
    }

    private fun deductReadyMadeStock(cafeteriaId: Int, lines: List<OrderLine>): Map<Int, Stock> =
        if (lines.isEmpty()) emptyMap()
        else orderStockService.deductStock(cafeteriaId, lines.associate { it.itemId to it.quantity })

    // Get all orders belonging to the logged-in customer
    @Transactional(readOnly = true)
    fun getMyOrders(): List<OrderResponse> {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can view their orders"
            )
        }

        val customerId = currentUserProvider.userId

        val orders = orderRepository
            .findAllByCustomer_IdOrderByCreatedAtDesc(customerId)

        return orders.map { order ->
            toOrderResponse(order)
        }
    }

    // Get details of one order belonging to the logged-in customer
    @Transactional(readOnly = true)
    fun getOrderDetails(orderId: Long): OrderResponse {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can view order details"
            )
        }

        val customerId = currentUserProvider.userId

        val order = orderRepository
            .findByIdAndCustomer_Id(orderId, customerId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            )

        return toOrderResponse(order)
    }

    // Cancel a pending order and restore its stock
    @Transactional
    fun cancelOrder(orderId: Long): OrderResponse {

        if (!currentUserProvider.role.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only customers can cancel orders"
            )
        }

        val customerId = currentUserProvider.userId

        // Customers can only cancel their own orders.
        // Lock the row while checking ownership, so the status checked next is the
        // current one and an order accepted a moment ago can't be cancelled.
        orderRepository.findByIdAndCustomer_IdForUpdate(orderId, customerId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found"
            )

        // Same cancel logic as the employee endpoint: locks the order, allows PENDING
        // only (409 otherwise), sets CANCELLED and restores the stock.
        val order = orderCancellationService.cancelOrder(orderId)

        return toOrderResponse(order)
    }

    // Convert Order entity to OrderResponse DTO
    private fun toOrderResponse(order: Order): OrderResponse {
        val cafeteria = order.cafeteria

        return OrderResponse(
            orderId = order.id
                ?: throw IllegalStateException("Order ID is missing"),

            cafeteriaId = cafeteria.cafeteriaId
                ?: throw IllegalStateException("Cafeteria ID is missing"),

            cafeteriaName = cafeteria.name,
            status = order.status,
            totalAmount = order.totalPrice,
            createdAt = order.createdAt,

            items = order.items.map { orderItem ->
                val resolvedItemId = orderItem.stock?.item?.itemId ?: 0

                OrderItemResponse(
                    itemId = resolvedItemId,
                    itemName = orderItem.itemName,
                    quantity = orderItem.quantity,
                    unitPrice = orderItem.unitPrice,
                    subtotal = orderItem.unitPrice.multiply(
                        BigDecimal.valueOf(orderItem.quantity.toLong())
                    ),
                    removedIngredients = orderItem.removedIngredientNames()
                )
            }
        )
    }
}