package com.university.backend.exceptions

import org.springframework.http.HttpStatus

data class SprintErrorResponse(
    val code: String,
    val message: String
)

class PaymentValidationException(
    val status: HttpStatus,
    val code: String,
    override val message: String
) : RuntimeException(message)