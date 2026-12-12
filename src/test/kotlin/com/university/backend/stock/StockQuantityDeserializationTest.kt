package com.university.backend.stock

import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.ReplenishStockRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper

class StockQuantityDeserializationTest {
    private val mapper = JsonMapper.builder().findAndAddModules().build()

    @Test
    fun `both requests accept JSON integers`() {
        val add = mapper.readValue("""{"catalogItemId":1,"initialQuantity":10000}""", AddStockRequest::class.java)
        val replenish = mapper.readValue("""{"quantity":1}""", ReplenishStockRequest::class.java)

        assertEquals(10000, add.initialQuantity)
        assertEquals(1, replenish.quantity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.5", "2.0", "1e2", "\"2\"", "\"two\"", "true", "[]", "2147483648"])
    fun `both requests reject invalid JSON quantity types and integer overflow`(quantity: String) {
        assertThrows<JacksonException> {
            mapper.readValue("""{"catalogItemId":1,"initialQuantity":$quantity}""", AddStockRequest::class.java)
        }
        assertThrows<JacksonException> {
            mapper.readValue("""{"quantity":$quantity}""", ReplenishStockRequest::class.java)
        }
    }
}
