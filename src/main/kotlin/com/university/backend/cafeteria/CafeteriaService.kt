package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CafeteriaEmployeeSummary
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.CustomerMenuIngredient
import com.university.backend.cafeteria.dtos.CustomerMenuItem
import com.university.backend.cafeteria.dtos.CustomerMenuResponse
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.ingredient.CafeteriaIngredientRepository
import com.university.backend.ingredient.ItemIngredientRepository
import com.university.backend.order.OrderCancellationService
import com.university.backend.order.OrderRepository
import com.university.backend.order.OrderStatus
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.session.SessionRepository
import com.university.backend.stock.StockRepository
import org.springframework.context.annotation.Lazy
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDateTime

@Service
class CafeteriaService(
    private val cafeteriaRepository: CafeteriaRepository,
    private val currentUserProvider: CurrentUserProvider,
    private val personRepository: PersonRepository,
    private val sessionRepository: SessionRepository,
    private val stockRepository: StockRepository,
    private val itemIngredientRepository: ItemIngredientRepository,
    private val cafeteriaIngredientRepository: CafeteriaIngredientRepository,
    private val orderRepository: OrderRepository,
    @Lazy private val orderCancellationService: OrderCancellationService
) {

    @Transactional(readOnly = true)
    fun getAllCafeterias(): List<Cafeteria> {
        return if (currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true)) {
            listOf(getCafeteriaEntityById(currentUserProvider.requireCafeteriaId()))
        } else {
            cafeteriaRepository.findAllByDeletedAtIsNull()
        }
    }

    @Transactional(readOnly = true)
    fun getCafeteriaById(id: Int): CafeteriaDetailResponse {
        val cafeteria = getCafeteriaEntityById(id)
        val employees = personRepository.findAllActiveByCafeteriaId(id)
            .filter { it.role?.roleName.equals("EMPLOYEE", ignoreCase = true) }
            .map { emp ->
                CafeteriaEmployeeSummary(
                    id = requireNotNull(emp.id),
                    fullName = emp.fullName,
                    email = emp.email,
                    phone = emp.phone,
                    roleName = emp.role?.roleName ?: "EMPLOYEE"
                )
            }

        return CafeteriaDetailResponse(
            cafeteriaId = requireNotNull(cafeteria.cafeteriaId),
            name = cafeteria.name,
            phone = cafeteria.phone,
            createdAt = cafeteria.createdAt,
            employees = employees,
            pausedAt = cafeteria.pausedAt
        )
    }

    @Transactional(readOnly = true)
    fun getMyCafeteria(): CafeteriaDetailResponse {
        return getCafeteriaById(currentUserProvider.requireCafeteriaId())
    }

    @Transactional(readOnly = true)
    fun getActiveCafeteriasForCustomer(): List<Cafeteria> {
        return cafeteriaRepository.findAllByDeletedAtIsNull()
    }

    @Transactional(readOnly = true)
    fun getCustomerMenu(cafeteriaId: Int): CustomerMenuResponse {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Cafeteria with ID $cafeteriaId not found") }

        val stocks = stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrueAndVisibleOnMenuTrue(cafeteriaId)
        val recipes = itemIngredientRepository
            .findRecipes(stocks.mapNotNull { it.item?.itemId })
            .groupBy { it.id.itemId }
        val balances = cafeteriaIngredientRepository
            .findAllByCafeteria_CafeteriaIdAndActiveTrue(cafeteriaId)
            .associate { it.ingredient.id to it.quantity }

        val menuItems = stocks.mapNotNull { stock ->
            val item = stock.item ?: return@mapNotNull null
            val itemId = requireNotNull(item.itemId)

            val ingredients = recipes[itemId].orEmpty().map { row ->
                val neededForOne = row.unit.convertTo(row.quantityRequired, row.ingredient.baseUnit)
                CustomerMenuIngredient(
                    ingredientId = row.id.ingredientId,
                    name = row.ingredient.name,
                    removable = row.removable,
                    available = (balances[row.id.ingredientId] ?: BigDecimal.ZERO) >= neededForOne
                )
            }
            val recipeBased = ingredients.isNotEmpty()

            // Items removed from the catalog stay only while finished stock remains
            if (!item.active && (recipeBased || stock.quantity == 0)) return@mapNotNull null

            CustomerMenuItem(
                itemId = itemId,
                name = item.name,
                price = item.price,
                available = cafeteria.pausedAt == null && if (recipeBased) {
                    ingredients.all { it.available || it.removable }
                } else {
                    stock.quantity > 0
                },
                ingredients = ingredients,
                imageUrl = item.imageUrl,
                description = item.description
            )
        }

        return CustomerMenuResponse(
            cafeteriaId = requireNotNull(cafeteria.cafeteriaId),
            cafeteriaName = cafeteria.name,
            items = menuItems,
            pausedAt = cafeteria.pausedAt
        )
    }

    @Transactional
    fun createCafeteria(request: CreateCafeteriaRequest): Cafeteria {
        val name = request.name.trim()
        val phone = request.phone.trim()
        validateUniqueCafeteria(name = name, phone = phone, excludeId = null)
        return cafeteriaRepository.save(Cafeteria(name = name, phone = phone))
    }

    @Transactional
    fun updateCafeteria(id: Int, request: UpdateCafeteriaRequest): Cafeteria {
        val cafeteria = getCafeteriaEntityById(id)
        val name = request.name.trim()
        val phone = request.phone.trim()
        validateUniqueCafeteria(name = name, phone = phone, excludeId = id)

        cafeteria.name = name
        cafeteria.phone = phone
        return cafeteriaRepository.save(cafeteria)
    }

    // Pausing takes the WRITE lock, so orders being created right now finish
    // first and new orders wait, then see pausedAt and are rejected. Existing
    // orders stay untouched: accepted ones can be finished, pending ones can
    // still be cancelled (or are auto-cancelled later by deleteCafeteria).
    @Transactional
    fun pauseCafeteria(id: Int): Cafeteria {
        val cafeteria = cafeteriaRepository.findActiveByIdForUpdate(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }
        if (cafeteria.pausedAt == null) {
            cafeteria.pausedAt = LocalDateTime.now()
        }
        return cafeteriaRepository.save(cafeteria)
    }

    @Transactional
    fun resumeCafeteria(id: Int): Cafeteria {
        val cafeteria = cafeteriaRepository.findActiveByIdForUpdate(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }
        cafeteria.pausedAt = null
        return cafeteriaRepository.save(cafeteria)
    }

    @Transactional
    fun deleteCafeteria(id: Int) {
        val cafeteria = cafeteriaRepository.findActiveByIdForDelete(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }

        // 1. ACCEPTED orders block deletion; PENDING orders are auto-cancelled
        // in this same transaction (the cafeteria WRITE lock above blocks new orders).
        val accepted = orderRepository.countByCafeteria_CafeteriaIdAndStatus(id, OrderStatus.ACCEPTED)
        if (accepted > 0) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cafeteria cannot be deleted because it has $accepted accepted orders"
            )
        }
        val pendingOrders = orderRepository.findAllByCafeteriaIdAndStatus(id, OrderStatus.PENDING)
        for (order in pendingOrders) {
            order.id?.let { orderId ->
                orderCancellationService.cancelOrder(orderId)
            }
        }

        // 2. Deactivate assigned non-admin employees and delete sessions
        val now = LocalDateTime.now()
        val assignedEmployees = personRepository.findAllActiveByCafeteriaId(id)

        for (person in assignedEmployees) {
            val roleName = person.role?.roleName.orEmpty()
            if (!roleName.equals("ADMIN", ignoreCase = true)) {
                person.deletedAt = now
                personRepository.save(person)
                person.id?.let { personId ->
                    sessionRepository.deleteAll(sessionRepository.findAllByPerson_Id(personId))
                }
            }
        }

        cafeteria.deletedAt = now
        cafeteriaRepository.save(cafeteria)
    }

    private fun validateUniqueCafeteria(name: String, phone: String, excludeId: Int?) {
        val nameExists = if (excludeId == null) {
            cafeteriaRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(name)
        } else {
            cafeteriaRepository.existsByNameIgnoreCaseAndCafeteriaIdNotAndDeletedAtIsNull(name, excludeId)
        }
        if (nameExists) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Cafeteria name already exists")
        }

        val phoneExists = if (excludeId == null) {
            cafeteriaRepository.existsByPhoneAndDeletedAtIsNull(phone)
        } else {
            cafeteriaRepository.existsByPhoneAndCafeteriaIdNotAndDeletedAtIsNull(phone, excludeId)
        }
        if (phoneExists) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Cafeteria phone already exists")
        }
    }

    private fun getCafeteriaEntityById(id: Int): Cafeteria {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }

        if (
            currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true) &&
            id != currentUserProvider.requireCafeteriaId()
        ) {
            throw AccessDeniedException("You can only view your assigned cafeteria")
        }

        return cafeteria
    }
}