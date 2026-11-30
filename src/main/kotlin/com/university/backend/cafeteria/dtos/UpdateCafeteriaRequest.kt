package com.university.backend.cafeteria.dtos

import jakarta.validation.constraints.NotBlank

data class UpdateCafeteriaRequest(
    @field:NotBlank(message = "Cafeteria name is required")
    val name: String,

    @field:NotBlank(message = "Cafeteria phone is required")
    val phone: String
)