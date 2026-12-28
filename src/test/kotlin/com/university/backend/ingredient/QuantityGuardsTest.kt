package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.order.Order
import com.university.backend.order.OrderIngredientService
import com.university.backend.person.Person
import com.university.backend.security.CurrentUserProvider
import com.university.backend.stock.dtos.ReplenishStockRequest
import jakarta.validation.Validation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import tools.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.util.Optional

class QuantityGuardsTest {

    private val maxQuantity = BigDecimal("99999999999.999")

    @Test
    fun `ingredient name shorter than 2 characters is rejected`() {
        Validation.buildDefaultValidatorFactory().use { factory ->
            val validator = factory.validator
            val tooShort = validator.validate(
                CreateIngredientRequest(name = "A", buyPrice = BigDecimal.ONE, baseUnit = IngredientUnit.KG)
            )
            assertTrue(tooShort.any { it.propertyPath.toString() == "name" })

            val ok = validator.validate(
                CreateIngredientRequest(name = "AB", buyPrice = BigDecimal.ONE, baseUnit = IngredientUnit.KG)
            )
            assertTrue(ok.none { it.propertyPath.toString() == "name" })
        }
    }

    @Test
    fun `ingredient name pattern accepts digits and rejects symbols or double spaces`() {
        Validation.buildDefaultValidatorFactory().use { factory ->
            val validator = factory.validator
            fun nameViolations(name: String): Boolean = validator.validate(
                CreateIngredientRequest(name = name, buyPrice = BigDecimal.ONE, baseUnit = IngredientUnit.KG)
            ).any { it.propertyPath.toString() == "name" }

            assertFalse(nameViolations("test2"))
            assertFalse(nameViolations("330ml"))
            assertFalse(nameViolations("Coffee Beans"))
            assertFalse(nameViolations("X 1234567"))
            assertTrue(nameViolations("Milk 3%"))
            assertTrue(nameViolations("Coca-Cola"))
            assertTrue(nameViolations("Coffee  Beans"))
        }
    }
    @Test
    fun `stock quantity deserializer rejects out-of-range and fractional values`() {
        val mapper = ObjectMapper()
        assertEquals(
            5,
            mapper.readValue("""{"quantity":5}""", ReplenishStockRequest::class.java).quantity
        )
        assertThrows(Exception::class.java) {
            mapper.readValue("""{"quantity":3000000000}""", ReplenishStockRequest::class.java)
        }
        assertThrows(Exception::class.java) {
            mapper.readValue("""{"quantity":9999999999999999999}""", ReplenishStockRequest::class.java)
        }
        assertThrows(Exception::class.java) {
            mapper.readValue("""{"quantity":2.5}""", ReplenishStockRequest::class.java)
        }
    }

    @Test
    fun `adding central stock beyond numeric precision is rejected`() {
        val ingredientRepository = mock(IngredientRepository::class.java)
        val movementService = mock(IngredientMovementService::class.java)
        val service = AdminIngredientService(
            ingredientRepository,
            mock(ItemIngredientRepository::class.java),
            mock(IngredientStockUpdateRepository::class.java),
            movementService,
            mock(CurrentUserProvider::class.java)
        )
        val ingredient = Ingredient().apply {
            id = 1
            name = "Coffee"
            baseUnit = IngredientUnit.KG
            stockQuantity = maxQuantity
            buyPrice = BigDecimal.ONE
            active = true
        }
        `when`(ingredientRepository.findByIdForUpdate(1)).thenReturn(ingredient)
        `when`(ingredientRepository.findFirstByNameIgnoreCase("Coffee")).thenReturn(ingredient)

        val ex = assertThrows(ResponseStatusException::class.java) {
            service.updateIngredient(
                1,
                UpdateIngredientRequest(
                    name = "Coffee",
                    buyPrice = BigDecimal.ONE,
                    baseUnit = IngredientUnit.KG,
                    quantityToAdd = BigDecimal.ONE
                )
            )
        }
        assertEquals(HttpStatus.BAD_REQUEST, ex.statusCode)
        verifyNoInteractions(movementService)
    }

    @Test
    fun `pulling beyond cafeteria stock precision is rejected`() {
        val ingredientRepository = mock(IngredientRepository::class.java)
        val cafeteriaIngredientRepository = mock(CafeteriaIngredientRepository::class.java)
        val cafeteriaRepository = mock(CafeteriaRepository::class.java)
        val movementService = mock(IngredientMovementService::class.java)
        val currentUser = mock(CurrentUserProvider::class.java)
        `when`(currentUser.requireCafeteriaId()).thenReturn(11)

        val service = EmployeeIngredientService(
            ingredientRepository,
            cafeteriaIngredientRepository,
            mock(ItemIngredientRepository::class.java),
            cafeteriaRepository,
            movementService,
            currentUser
        )
        val cafe = Cafeteria().apply { cafeteriaId = 11 }
        `when`(cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(11)).thenReturn(Optional.of(cafe))
        val central = Ingredient().apply {
            id = 3
            name = "Coffee"
            baseUnit = IngredientUnit.KG
            stockQuantity = BigDecimal("100")
            active = true
        }
        `when`(ingredientRepository.findByIdForUpdate(3)).thenReturn(central)
        val local = CafeteriaIngredient().apply {
            cafeteria = cafe
            ingredient = central
            quantity = maxQuantity
            active = true
        }
        `when`(cafeteriaIngredientRepository.findByCafeteriaIdAndIngredientIdForUpdate(11, 3))
            .thenReturn(local)

        val ex = assertThrows(ResponseStatusException::class.java) {
            service.pullIngredientFromAdmin(11, PullIngredientStockRequest(3, BigDecimal.ONE))
        }
        assertEquals(HttpStatus.BAD_REQUEST, ex.statusCode)
        verifyNoInteractions(movementService)
    }

    @Test
    fun `restore at full balance discards the excess and records it`() {
        val cafeteriaIngredientRepository = mock(CafeteriaIngredientRepository::class.java)
        val movementRepository = mock(IngredientStockUpdateRepository::class.java)
        val movementService = mock(IngredientMovementService::class.java)
        val service = OrderIngredientService(cafeteriaIngredientRepository, movementRepository, movementService)

        val ingredient = Ingredient().apply {
            id = 3
            name = "Coffee"
            baseUnit = IngredientUnit.KG
            stockQuantity = maxQuantity
            active = true
        }
        val deduction = IngredientStockUpdate().apply {
            movementType = IngredientMovementType.ORDER_DEDUCTION
            previousQuantity = BigDecimal("10")
            newQuantity = BigDecimal.ZERO
            unit = IngredientUnit.KG
            this.ingredient = ingredient
        }
        `when`(movementRepository.findAllByOrder_Id(1L)).thenReturn(listOf(deduction))
        val balance = CafeteriaIngredient().apply {
            this.ingredient = ingredient
            quantity = maxQuantity
            active = true
        }
        `when`(cafeteriaIngredientRepository.findAllForUpdate(11, listOf(3))).thenReturn(listOf(balance))

        val cafe = Cafeteria().apply { cafeteriaId = 11 }
        val order = Order().apply {
            id = 1L
            cafeteria = cafe
            customer = Person().apply { id = 7L }
        }

        service.restore(order)

        assertEquals(maxQuantity, balance.quantity)
        verify(movementService).record(
            IngredientMovementType.ORDER_CANCEL_RESTORE, ingredient, cafe,
            maxQuantity, maxQuantity, 7L, order, BigDecimal("10.000")
        )
    }

    @Test
    fun `restore beyond the ceiling is clamped and the excess is recorded as discarded`() {
        val cafeteriaIngredientRepository = mock(CafeteriaIngredientRepository::class.java)
        val movementRepository = mock(IngredientStockUpdateRepository::class.java)
        val movementService = mock(IngredientMovementService::class.java)
        val service = OrderIngredientService(cafeteriaIngredientRepository, movementRepository, movementService)

        val ingredient = Ingredient().apply {
            id = 3
            name = "Coffee"
            baseUnit = IngredientUnit.KG
            stockQuantity = maxQuantity
            active = true
        }
        val deduction = IngredientStockUpdate().apply {
            movementType = IngredientMovementType.ORDER_DEDUCTION
            previousQuantity = BigDecimal("10")
            newQuantity = BigDecimal.ZERO
            unit = IngredientUnit.KG
            this.ingredient = ingredient
        }
        `when`(movementRepository.findAllByOrder_Id(1L)).thenReturn(listOf(deduction))
        val nearMax = BigDecimal("99999999994.999")
        val balance = CafeteriaIngredient().apply {
            this.ingredient = ingredient
            quantity = nearMax
            active = true
        }
        `when`(cafeteriaIngredientRepository.findAllForUpdate(11, listOf(3))).thenReturn(listOf(balance))

        val cafe = Cafeteria().apply { cafeteriaId = 11 }
        val order = Order().apply {
            id = 1L
            cafeteria = cafe
            customer = Person().apply { id = 7L }
        }

        service.restore(order)

        assertEquals(maxQuantity, balance.quantity)
        verify(movementService).record(
            IngredientMovementType.ORDER_CANCEL_RESTORE, ingredient, cafe,
            nearMax, maxQuantity, 7L, order, BigDecimal("5.000")
        )
    }
}
