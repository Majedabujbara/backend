package com.university.backend.item

import com.university.backend.item.dto.CreateItemRequest
import com.university.backend.item.exceptions.ItemNotFoundException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.math.BigDecimal

class ItemServiceTest {

    private lateinit var itemRepository: ItemRepository
    private lateinit var itemService: ItemService

    @BeforeEach
    fun setUp() {
        itemRepository = mock(ItemRepository::class.java)
        itemService = ItemService(itemRepository)
    }

    @Test
    fun `deleteItem performs soft delete without removing item`() {
        val item = Item(
            itemId = 1,
            name = "Burger",
            price = BigDecimal("2.50"),
            active = true
        )

        `when`(
            itemRepository.findByItemIdAndActiveTrue(1)
        ).thenReturn(item)

        itemService.deleteItem(1)

        assertFalse(item.active)
        assertEquals(1, item.itemId)
        assertEquals("Burger", item.name)
        assertEquals(BigDecimal("2.50"), item.price)

        verify(itemRepository).findByItemIdAndActiveTrue(1)
        verify(itemRepository).save(item)
        verify(itemRepository, never()).delete(item)
        verify(itemRepository, never()).deleteById(1)
        verifyNoMoreInteractions(itemRepository)
    }

    @Test
    fun `deleteItem rejects an already inactive item`() {
        `when`(
            itemRepository.findByItemIdAndActiveTrue(1)
        ).thenReturn(null)

        assertThrows(ItemNotFoundException::class.java) {
            itemService.deleteItem(1)
        }

        verify(itemRepository).findByItemIdAndActiveTrue(1)
        verifyNoMoreInteractions(itemRepository)
    }

    @Test
    fun `createItem allows reusing inactive item name with new ID`() {
        val oldItem = Item(
            itemId = 1,
            name = "Burger",
            price = BigDecimal("2.50"),
            active = false
        )

        val request = CreateItemRequest(
            name = "Burger",
            price = BigDecimal("3.50")
        )

        `when`(
            itemRepository.existsByNameIgnoreCaseAndActiveTrue("Burger")
        ).thenReturn(false)

        doAnswer { invocation ->
            val newItem = invocation.getArgument<Item>(0)

            assertNull(newItem.itemId)
            assertNotSame(oldItem, newItem)

            newItem.itemId = 2
            newItem
        }.`when`(itemRepository).save(any(Item::class.java))

        val response = itemService.createItem(request)

        assertEquals(2, response.itemId)
        assertNotEquals(oldItem.itemId, response.itemId)
        assertEquals("Burger", response.name)
        assertEquals(BigDecimal("3.50"), response.price)
        assertTrue(response.active)

        assertFalse(oldItem.active)
        assertEquals(BigDecimal("2.50"), oldItem.price)

        verify(itemRepository).existsByNameIgnoreCaseAndActiveTrue("Burger")
        verify(itemRepository).save(any(Item::class.java))
        verifyNoMoreInteractions(itemRepository)
    }

    @Test
    fun `createItem rejects duplicate active item name`() {
        val request = CreateItemRequest(
            name = "Burger",
            price = BigDecimal("3.50")
        )

        `when`(
            itemRepository.existsByNameIgnoreCaseAndActiveTrue("Burger")
        ).thenReturn(true)

        assertThrows(IllegalArgumentException::class.java) {
            itemService.createItem(request)
        }

        verify(itemRepository).existsByNameIgnoreCaseAndActiveTrue("Burger")
        verifyNoMoreInteractions(itemRepository)
    }

    @Test
    fun `getActiveItemById does not return inactive item`() {
        `when`(
            itemRepository.findByItemIdAndActiveTrue(1)
        ).thenReturn(null)

        assertThrows(ItemNotFoundException::class.java) {
            itemService.getActiveItemById(1)
        }

        verify(itemRepository).findByItemIdAndActiveTrue(1)
        verifyNoMoreInteractions(itemRepository)
    }
}
