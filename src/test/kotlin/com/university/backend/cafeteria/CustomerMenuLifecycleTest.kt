package com.university.backend.cafeteria

import com.university.backend.item.Item
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.session.SessionRepository
import com.university.backend.stock.Stock
import com.university.backend.stock.StockRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.math.BigDecimal
import java.util.Optional

class CustomerMenuLifecycleTest {

    private lateinit var cafeteriaRepository: CafeteriaRepository
    private lateinit var stockRepository: StockRepository
    private lateinit var cafeteriaService: CafeteriaService
    private lateinit var cafeteria: Cafeteria

    @BeforeEach
    fun setUp() {
        cafeteriaRepository = mock(CafeteriaRepository::class.java)
        stockRepository = mock(StockRepository::class.java)

        cafeteriaService = CafeteriaService(
            cafeteriaRepository,
            mock(CurrentUserProvider::class.java),
            mock(PersonRepository::class.java),
            mock(SessionRepository::class.java),
            stockRepository
        )

        cafeteria = Cafeteria(
            cafeteriaId = 5,
            name = "Main Campus Cafeteria"
        )

        `when`(
            cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(5)
        ).thenReturn(Optional.of(cafeteria))
    }

    @Test
    fun `customer menu includes inactive item when stock quantity is positive`() {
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

        val response = cafeteriaService.getCustomerMenu(5)
        val items = response["items"] as List<*>

        assertEquals(1, items.size)

        val menuItem = items[0] as Map<*, *>

        assertEquals(1, menuItem["itemId"])
        assertEquals("Burger", menuItem["name"])
        assertEquals(BigDecimal("2.50"), menuItem["price"])
        assertEquals(true, menuItem["available"])
        assertFalse(menuItem.containsKey("quantity"))

        assertFalse(item.active)
        assertEquals(10, stock.quantity)
    }

    @Test
    fun `customer menu excludes inactive item when stock quantity is zero`() {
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
            quantity = 0,
            active = true
        )

        `when`(
            stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(5)
        ).thenReturn(listOf(stock))

        val response = cafeteriaService.getCustomerMenu(5)
        val items = response["items"] as List<*>

        assertTrue(items.isEmpty())
    }

    @Test
    fun `customer menu includes active item when stock is available`() {
        val item = Item(
            itemId = 2,
            name = "Pizza",
            price = BigDecimal("3.50"),
            active = true
        )

        val stock = Stock(
            stockId = 2,
            cafeteria = cafeteria,
            item = item,
            quantity = 5,
            active = true
        )

        `when`(
            stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(5)
        ).thenReturn(listOf(stock))

        val response = cafeteriaService.getCustomerMenu(5)
        val items = response["items"] as List<*>

        assertEquals(1, items.size)

        val menuItem = items[0] as Map<*, *>

        assertEquals(2, menuItem["itemId"])
        assertEquals(true, menuItem["available"])
    }

    @Test
    fun `customer menu excludes active item when stock quantity is zero`() {
        val item = Item(
            itemId = 2,
            name = "Pizza",
            price = BigDecimal("3.50"),
            active = true
        )

        val stock = Stock(
            stockId = 2,
            cafeteria = cafeteria,
            item = item,
            quantity = 0,
            active = true
        )

        `when`(
            stockRepository.findAllByCafeteriaCafeteriaIdAndActiveTrue(5)
        ).thenReturn(listOf(stock))

        val response = cafeteriaService.getCustomerMenu(5)
        val items = response["items"] as List<*>

        assertTrue(items.isEmpty())
    }
}
