package com.university.backend.stock

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.item.ItemRepository
import com.university.backend.item.ItemResponse
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.ReplenishStockRequest
import com.university.backend.stock.dtos.StockResponse
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import com.university.backend.stock.dtos.ReplenishStockRequest

interface StockHistoryRecorder {
    fun recordStockChange(
        stock: Stock,
        employeeId: Long,
        previousQuantity: Int,
        newQuantity: Int
    )
}

@Service
class StockService(
    private val stockRepository: StockRepository,
    private val itemRepository: ItemRepository,
    private val cafeteriaRepository: CafeteriaRepository,
    private val personRepository: PersonRepository,
    private val stockHistoryRecorder: StockHistoryRecorder
)
{

    fun getMyCafeteriaStock(): List<StockResponse> {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        return stockRepository.findAllByCafeteria_CafeteriaIdAndActiveTrue(cafeteriaId)
            .map { stock -> stock.toResponse(cafeteriaId) }
    }

    @Transactional
    fun addItemToMyStock(request: AddStockRequest): StockResponse {
        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val itemId = request.catalogItemId
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Item ID is required")
        val initialQuantity = request.initialQuantity
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Initial quantity is required")

        if (initialQuantity <= 0) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Initial quantity must be greater than zero")
        }

        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Item not found or not active in catalog")

        if (stockRepository.existsByCafeteria_CafeteriaIdAndItem_ItemId(cafeteriaId, itemId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Item already exists in this cafeteria's stock")
        }

        val savedStock = stockRepository.save(
            Stock().apply {
                this.cafeteria = cafeteria
                this.item = item
                this.quantity = initialQuantity
                this.active = true
            }
        )

        val employeeId = employee.id
            ?: throw IllegalStateException("Employee ID cannot be null")

        stockHistoryRecorder.recordStockChange(
            stock = savedStock,
            employeeId = employeeId,
            previousQuantity = 0,
            newQuantity = initialQuantity
        )

        return savedStock.toResponse(cafeteriaId)
    }


    @Transactional
    fun replenishStock(
        stockId: Int,
        request: ReplenishStockRequest
    ): StockResponse {

        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()

        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Cafeteria not found"
            )

        val quantityToAdd = request.quantityToAdd
            ?: throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Quantity to add is required"
            )

        if (quantityToAdd <= 0) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Quantity to add must be greater than zero"
            )
        }

        val stock = stockRepository.findByIdForUpdate(stockId)
            .orElseThrow {
                ResponseStatusException(HttpStatus.NOT_FOUND, "Stock not found")
            }

        if (stock.cafeteria?.cafeteriaId != cafeteriaId) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Stock does not belong to your cafeteria"
            )
        }

        if (!stock.active) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Stock is inactive"
            )
        }

        val item = stock.item
            ?: throw IllegalStateException("Stock item cannot be null")

        if (!item.active) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Item is inactive in catalog"
            )
        }

        val previousQuantity = stock.quantity

        if (quantityToAdd > Int.MAX_VALUE - previousQuantity) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Stock quantity exceeds the maximum allowed value"
            )
        }

        val newQuantity = previousQuantity + quantityToAdd

        stock.quantity = newQuantity
        stockRepository.save(stock)

        val employeeId = employee.id
            ?: throw IllegalStateException("Employee ID cannot be null")

        stockHistoryRecorder.recordStockChange(
            stock = stock,
            employeeId = employeeId,
            previousQuantity = previousQuantity,
            newQuantity = newQuantity
        )

        return stock.toResponse(cafeteriaId)
    }

    private fun getAuthenticatedEmployeeAndCafeteria(): Pair<Person, Cafeteria> {
        val auth = SecurityContextHolder.getContext().authentication
        val email = auth?.name
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not authenticated")

        val person = personRepository.findByEmailAndDeletedAtIsNull(email)
            .orElseThrow { ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employee account not found") }

        if (person.deletedAt != null) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Employee account is inactive")
        }

        val roleName = person.role?.roleName?.uppercase()
        if (roleName != "EMPLOYEE") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only employees can manage stock")
        }

        val assignedCafeteriaId = person.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Employee is not assigned to any cafeteria")

        val activeCafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(assignedCafeteriaId)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found or inactive") }

        return person to activeCafeteria
    }

    private fun Stock.toResponse(cafeteriaId: Int): StockResponse {
        val itemEntity = this.item
            ?: throw IllegalStateException("Stock item cannot be null")

        return StockResponse(
            stockId = this.stockId ?: 0,
            cafeteriaId = cafeteriaId,
            itemId = itemEntity.itemId ?: 0,
            itemName = itemEntity.name,
            itemPrice = itemEntity.price,
            itemActiveInCatalog = itemEntity.active,
            quantity = this.quantity,
            stockActive = this.active
        )
    }


    fun getAvailableItemsForMyCafeteria(): List<ItemResponse> {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val alreadyStocked = stockRepository.findItemIdsByCafeteriaId(cafeteriaId).toSet()

        return itemRepository.findAllByActiveTrueOrderByItemIdAsc()
            .filter { it.itemId !in alreadyStocked }
            .map { ItemResponse.from(it) }
    }

    @Transactional
    fun replenishMyStock(stockId: Int, request: ReplenishStockRequest): StockResponse {
        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val added = request.quantity
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity is required")
        if (added <= 0) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Added quantity must be a positive integer")
        }

        // Locks the row until commit (see StockRepository.findByIdForUpdate).
        val stock = stockRepository.findByIdForUpdate(stockId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Stock record not found")

        if (stock.cafeteria?.cafeteriaId != cafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify another cafeteria's stock")
        }
        if (!stock.active) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "This stock record is no longer available")
        }
        val item = stock.item ?: throw IllegalStateException("Stock item cannot be null")
        if (!item.active) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Item was removed from the catalog and cannot be replenished")
        }

        val previousQuantity = stock.quantity
        val newQuantity = try {
            Math.addExact(previousQuantity, added)
        } catch (e: ArithmeticException) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity is too large")
        }

        // Increment, never replace.
        stock.quantity = newQuantity
        val saved = stockRepository.save(stock)

        // Same transaction: the quantity change and the history record succeed or fail together.
        employee.id?.let { empId ->
            stockHistoryRecorder?.recordStockChange(
                stock = saved,
                employeeId = empId,
                previousQuantity = previousQuantity,
                newQuantity = newQuantity
            )
        }

        return saved.toResponse(cafeteriaId)
    }


}