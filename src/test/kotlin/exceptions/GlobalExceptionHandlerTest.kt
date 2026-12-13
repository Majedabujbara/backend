
package com.university.backend.exceptions

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `return 409 for invalid order state`() {
        val exception = ConflictException(
            code = "INVALID_ORDER_STATE",
            message = "Invalid order state"
        )

        val response = handler.handleConflictException(exception)

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("INVALID_ORDER_STATE", response.body?.code)
        assertEquals("Invalid order state", response.body?.message)
    }

    @Test
    fun `return 409 for already cancelled order`() {
        val exception = ConflictException(
            code = "ORDER_ALREADY_CANCELLED",
            message = "Order is already cancelled"
        )

        val response = handler.handleConflictException(exception)

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("ORDER_ALREADY_CANCELLED", response.body?.code)
        assertEquals("Order is already cancelled", response.body?.message)
    }

    @Test
    fun `return 409 for duplicate payment`() {
        val exception = ConflictException(
            code = "PAYMENT_ALREADY_EXISTS",
            message = "Payment already exists"
        )

        val response = handler.handleConflictException(exception)

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("PAYMENT_ALREADY_EXISTS", response.body?.code)
        assertEquals("Payment already exists", response.body?.message)
    }

    @Test
    fun `return 409 for duplicate receipt`() {
        val exception = ConflictException(
            code = "RECEIPT_ALREADY_EXISTS",
            message = "Receipt already exists"
        )

        val response = handler.handleConflictException(exception)

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("RECEIPT_ALREADY_EXISTS", response.body?.code)
        assertEquals("Receipt already exists", response.body?.message)
    }

    @Test
    fun `return 409 for pessimistic locking failure`() {
        val exception = PessimisticLockingFailureException(
            "Lock failed"
        )

        val response = handler.handleConcurrencyConflict(exception)

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("STOCK_CONFLICT", response.body?.code)
    }

    @Test
    fun `return 409 for optimistic locking failure`() {
        val exception = OptimisticLockingFailureException(
            "Concurrent modification"
        )

        val response = handler.handleConcurrencyConflict(exception)

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals("STOCK_CONFLICT", response.body?.code)
    }

    @Test
    fun `return 400 for insufficient stock`() {
        val response = handler.handleInsufficientStock(
            InsufficientStockException()
        )

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("INSUFFICIENT_STOCK", response.body?.code)
        assertEquals(
            "Requested quantity is not available",
            response.body?.message
        )
    }

    @Test
    fun `preserve existing response status and message`() {
        val exception = ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Resource not found"
        )

        val response = handler.handleResponseStatusException(exception)

        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertEquals("Resource not found", response.body?.message)
        assertEquals("REQUEST_FAILED", response.body?.code)
        assertNull(response.body?.errors)
    }

    @Test
    fun `preserve validation errors in response`() {
        val errors = mapOf(
            "quantity" to "Must be greater than zero"
        )

        val response = ApiErrorResponse(
            message = "Validation failed",
            errors = errors
        )

        assertEquals("Validation failed", response.message)
        assertEquals(errors, response.errors)
        assertEquals("REQUEST_FAILED", response.code)
    }
    @RestController
    class TestController {

        @GetMapping("/test/conflict")
        fun conflict(): String {
            throw ConflictException(
                code = "INVALID_ORDER_STATE",
                message = "Invalid order state"
            )
        }

        @GetMapping("/test/stock")
        fun insufficientStock(): String {
            throw InsufficientStockException()
        }
    }

    @Test
    fun `verify conflict HTTP response`() {

        val mockMvc = MockMvcBuilders
            .standaloneSetup(TestController())
            .setControllerAdvice(handler)
            .build()

        mockMvc.perform(get("/test/conflict"))
            .andExpect(status().isConflict)
            .andExpect(
                jsonPath("$.code").value("INVALID_ORDER_STATE")
            )
            .andExpect(
                jsonPath("$.message").value("Invalid order state")
            )
    }

    @Test
    fun `verify insufficient stock HTTP response`() {

        val mockMvc = MockMvcBuilders
            .standaloneSetup(TestController())
            .setControllerAdvice(handler)
            .build()

        mockMvc.perform(get("/test/stock"))
            .andExpect(status().isBadRequest)
            .andExpect(
                jsonPath("$.code").value("INSUFFICIENT_STOCK")
            )
            .andExpect(
                jsonPath("$.message")
                    .value("Requested quantity is not available")
            )
    }
}
