package com.university.backend.cafeteria.dtos

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class UpdateCafeteriaRequest(

    @field:NotBlank(message = "Cafeteria name is required")
    @field:Size(min = 2, max = 100, message = "Cafeteria name must be between 2 and 100 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]{2,}(?: [A-Za-z\\u0600-\\u06FF]+)*$",
        message = "Cafeteria name must contain letters only with a single space between words"
    )
    val name: String,

    @field:NotBlank(message = "Cafeteria phone is required")
    @field:Pattern(
        regexp = "^07[789]\\d{7}$",
        message = "Phone number must be a valid 10-digit Jordanian number starting with 077, 078, or 079"
    )
    val phone: String
)