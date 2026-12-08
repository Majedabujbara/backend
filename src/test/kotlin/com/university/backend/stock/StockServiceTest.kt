package com.university.backend.stock

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.item.Item
import com.university.backend.item.ItemRepository
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.roles.Role
import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.ReplenishStockRequest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.Optional

class StockServiceTest {

    private lateinit var stockRepository: StockRepository
    private lateinit var itemRepository: ItemRepository
    private lateinit var cafeteriaRepository: CafeteriaRepository
    private lateinit var personRepository: PersonRepository
    private lateinit var stockHistoryRecorder: StockHistoryRecorder
    private lateinit var stockService: StockService
    private lateinit var cafeteria: Cafeteria

    @BeforeEach
    fun setUp() {
        stockRepository = mock(StockRepository::class.java)
        itemRepository = mock(ItemRepository::class.java)
        cafeteriaRepository = mock(CafeteriaRepository::class.java)
        personRepository = mock(PersonRepository::class.java)
        stockHistoryRecorder = mock(StockHistoryRecorder::class.java)

        stockService = StockService(
            stockRepository,
            itemRepository,
            cafeteriaRepository,
            personRepository,
            stockHistoryRecorder
        )

        cafeteria = Cafeteria(
            cafeteriaId = 5,
            name = "Main Campus Cafeteria"
        )

        val employee = Person().apply {
            id = 13L
            email = "employee@emp.com"
            role = Role(id = 2L, roleName = "EMPLOYEE")
            this.cafeteria = this@StockServiceTest.cafeteria
        }

        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(
                employee.email,
                null,
                emptyList()
            )

        `when`(
            personRepository.findByEmailAndDeletedAtIsNull(employee.email)
        ).thenReturn(Optional.of(employee))

        `when`(
            cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(5)
        ).thenReturn(Optional.of(cafeteria))
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `addItemToMyStock rejects inactive catalog item`() {
        val request = AddStockRequest(
            catalogItemId = 1,
            initialQuantity = 10
        )

        `when`(
            itemRepository.findByItemIdAndActiveTrue(1)
        ).thenReturn(null)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            stockService.addItemToMyStock(request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals(
            "Item not found or not active in catalog",
            exception.reason
        )

        verify(itemRepository).findByItemIdAndActiveTrue(1)
        verifyNoInteractions(stockRepository)
        verifyNoInteractions(stockHistoryRecorder)
    }

    @Test
    fun `replenishMyStock rejects inactive catalog item without changing stock or history`() {
        val item = Item(
            itemId = 1,
            name = "Burger",
            price = BigDecimal("2.50"),
            active = false
        )

        val stock = Stock(
            stockId = 1,
            cafeteria = cafeteria,
            item = item,
            quantity = 10,
            active = true
        )

        `when`(
            stockRepository.findByIdForUpdate(1)
        ).thenReturn(stock)

        val request = ReplenishStockRequest(quantity = 5)

        val exception = assertThrows(
            ResponseStatusException::class.java
        ) {
            stockService.replenishMyStock(1, request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals(
            "Item was removed from the catalog and cannot be replenished",
            exception.reason
        )

        assertEquals(10, stock.quantity)
        assertTrue(stock.active)
        assertFalse(item.active)

        verify(stockRepository).findByIdForUpdate(1)
        verifyNoMoreInteractions(stockRepository)
        verifyNoInteractions(stockHistoryRecorder)
    }

    @Test
    fun `existing stock remains visible to employee after catalog item deletion`() {
        val item = Item(
            itemId = 1,
            name = "Burger",
            price = BigDecimal("2.50"),
            active = false
        )

        val stock = Stock(
            stockId = 1,
            cafeteria = cafeteria,
            item = item,
            quantity = 10,
            active = true
        )

        `when`(
            stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(5)
        ).thenReturn(listOf(stock))

        val result = stockService.getMyCafeteriaStock()

        assertEquals(1, result.size)
        assertEquals(1, result[0].stockId)
        assertEquals(1, result[0].itemId)
        assertEquals(10, result[0].quantity)
        assertFalse(result[0].itemActiveInCatalog)
        assertTrue(result[0].stockActive)

        verify(stockRepository)
            .findAllByCafeteriaCafeteriaIdAndActiveTrue(5)

        verifyNoMoreInteractions(stockRepository)
        verifyNoInteractions(stockHistoryRecorder)
    }
}
