package com.university.backend.registration.dtos

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterRequest(

    @field:NotBlank(message = "Full name is required")
    @field:Size(
        min = 2,
        max = 75,
        message = "Full name must be between 2 and 75 characters"
    )
    @field:Pattern(
        regexp = "^[\\p{L}][\\p{L} .'-]*[\\p{L}]$",
        message = "Full name contains invalid characters"
    )
    val fullName: String,

    @field:NotBlank(message = "Phone number is required")
    @field:Pattern(
        regexp = "^(?=.*[1-9])\\+?[0-9]{8,15}$",
        message = "Please provide a valid phone number"
    )
    val phone: String,

    @field:NotBlank(message = "Email is required")
    @field:Email(message = "Please provide a valid email address")
    @field:Size(max = 150, message = "Email must not exceed 150 characters")
    val email: String,

    @field:NotBlank(message = "Password is required")
    val password: String
)