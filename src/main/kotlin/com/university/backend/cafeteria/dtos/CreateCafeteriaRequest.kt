package com.university.backend.cafeteria.dtos

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CreateCafeteriaRequest(

    @field:NotBlank(message = "Cafeteria name is required")
    @field:Size(min = 2, max = 100, message = "Cafeteria name must be between 2 and 100 characters")
    @field:Pattern(
        regexp = "^(?=.*\\p{L})[\\p{L}\\p{N}][\\p{L}\\p{N} .,'&()\\-]{0,98}[\\p{L}\\p{N}]$",
        message = "Cafeteria name contains invalid characters"
    )
    val name: String,

    @field:NotBlank(message = "Cafeteria phone is required")
    @field:Pattern(
        regexp = "^(?=.*[1-9])\\+?[0-9]{10,15}$",
        message = "Phone number must contain 10 to 15 digits and cannot be all zeros"
    )
    val phone: String
)
