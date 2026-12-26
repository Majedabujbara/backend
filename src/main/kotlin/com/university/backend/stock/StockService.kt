package com.university.backend.stock

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.item.ItemRepository
import com.university.backend.item.ItemService
import com.university.backend.item.dto.ItemResponse
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.ReplenishStockRequest
import com.university.backend.stock.dtos.SetMenuVisibilityRequest
import com.university.backend.stock.dtos.StockResponse
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

private const val MIN_STOCK_QUANTITY = 1
private const val MAX_STOCK_QUANTITY = 10000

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
    private val itemService: ItemService,
    private val cafeteriaRepository: CafeteriaRepository,
    private val personRepository: PersonRepository,
    private val stockHistoryRecorder: StockHistoryRecorder
) {

    fun getMyCafeteriaStock(): List<StockResponse> {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        return stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(cafeteriaId)
            .map { stock -> stock.toResponse(cafeteriaId) }
    }

    fun getAvailableItemsForMyCafeteria(): List<ItemResponse> {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val alreadyStocked = stockRepository.findItemIdsByCafeteriaId(cafeteriaId).toSet()

        return itemService.getAllActiveItems().filter { it.itemId !in alreadyStocked }
    }

    @Transactional
    fun addItemToMyStock(request: AddStockRequest): StockResponse {
        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val itemId = request.catalogItemId
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Catalog item ID is required")
        val initialQuantity = request.initialQuantity
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Initial quantity is required")

        if (initialQuantity !in MIN_STOCK_QUANTITY..MAX_STOCK_QUANTITY) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Initial quantity must be between $MIN_STOCK_QUANTITY and $MAX_STOCK_QUANTITY"
            )
        }

        val item = itemRepository.findByItemIdAndActiveTrue(itemId)
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Item not found or not active in catalog")

        if (stockRepository.existsByCafeteriaCafeteriaIdAndItemItemId(cafeteriaId, itemId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Item already exists in this cafeteria's stock")
        }

        val savedStock: Stock = stockRepository.save(
            Stock().apply {
                this.cafeteria = cafeteria
                this.item = item
                this.quantity = initialQuantity
                this.active = true
                this.visibleOnMenu = false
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
    fun replenishMyStock(stockId: Int, request: ReplenishStockRequest): StockResponse {
        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val added = request.quantity
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity is required")
        if (added < MIN_STOCK_QUANTITY) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Added quantity must be at least $MIN_STOCK_QUANTITY"
            )
        }

        val stock: Stock = stockRepository.findByIdForUpdate(stockId)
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
        } catch (_: ArithmeticException) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity is too large")
        }

        if (newQuantity > MAX_STOCK_QUANTITY) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Total stock quantity cannot exceed $MAX_STOCK_QUANTITY"
            )
        }

        stock.quantity = newQuantity
        val saved: Stock = stockRepository.save(stock)

        val employeeId = employee.id
            ?: throw IllegalStateException("Employee ID cannot be null")

        stockHistoryRecorder.recordStockChange(
            stock = saved,
            employeeId = employeeId,
            previousQuantity = previousQuantity,
            newQuantity = newQuantity
        )

        return saved.toResponse(cafeteriaId)
    }

    @Transactional
    fun setMenuVisibility(stockId: Int, request: SetMenuVisibilityRequest): StockResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val cafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val visible = request.visibleOnMenu
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "visibleOnMenu is required")

        val stock = stockRepository.findByIdForUpdate(stockId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Stock record not found")

        if (stock.cafeteria?.cafeteriaId != cafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify another cafeteria's stock")
        }
        if (!stock.active) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "This stock record is no longer available")
        }

        stock.visibleOnMenu = visible
        val saved = stockRepository.save(stock)
        return saved.toResponse(cafeteriaId)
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
            stockActive = this.active,
            visibleOnMenu = this.visibleOnMenu
        )
    }
}