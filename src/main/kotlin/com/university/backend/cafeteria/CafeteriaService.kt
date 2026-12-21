package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CafeteriaEmployeeSummary
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.session.SessionRepository
import com.university.backend.stock.StockRepository
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime
import com.university.backend.ingredient.ItemAvailabilityService
import com.university.backend.ingredient.ItemIngredientRepository

@Service
class CafeteriaService(
    private val cafeteriaRepository: CafeteriaRepository,
    private val currentUserProvider: CurrentUserProvider,
    private val personRepository: PersonRepository,
    private val sessionRepository: SessionRepository,
    private val stockRepository: StockRepository,
    private val itemAvailabilityService: ItemAvailabilityService,
    private val itemIngredientRepository: ItemIngredientRepository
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
            employees = employees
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
    fun getCustomerMenu(cafeteriaId: Int): Map<String, Any> {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Cafeteria with ID $cafeteriaId not found") }

        val menuItems = stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(cafeteriaId)
            // Catalog items stay on the menu (out-of-stock ones shown as not enough quantity).
            // Items removed from the catalog stay only while stock remains, since they can't be restocked.
            .filter { stock -> stock.item != null && (stock.quantity > 0 || stock.item?.active == true) }
            .map { stock ->
                val item = requireNotNull(stock.item)

                val available = itemAvailabilityService.isItemAvailable(
                    itemId = requireNotNull(item.itemId),
                    cafeteriaId = cafeteriaId,
                    itemStockQuantity = stock.quantity
                )

                val ingredients = itemIngredientRepository
                    .findAllByItemId(requireNotNull(item.itemId))
                    .map { recipeIngredient ->
                        mapOf(
                            "ingredientId" to requireNotNull(recipeIngredient.ingredient.id),
                            "name" to recipeIngredient.ingredient.name,
                            "isRemovable" to recipeIngredient.removable
                        )
                    }

                mapOf(
                    "itemId" to requireNotNull(item.itemId),
                    "name" to item.name,
                    "price" to item.price,
                    "isAvailable" to available,
                    "ingredients" to ingredients
                )
            }

        return mapOf(
            "cafeteriaId" to requireNotNull(cafeteria.cafeteriaId),
            "cafeteriaName" to cafeteria.name,
            "items" to menuItems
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

    @Transactional
    fun deleteCafeteria(id: Int) {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }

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