package com.university.backend.person.dtos

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

/** Body of PUT /api/users/me: a user updates their own name and phone (not their email). */
data class UpdateProfileRequest(

    @field:NotBlank(message = "Full name is required")
    @field:Size(max = 75, message = "Full name must not exceed 75 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]+(?: [A-Za-z\\u0600-\\u06FF]+)*$",
        message = "Full name must contain letters only without numbers or special characters"
    )
    val fullName: String,

    @field:NotBlank(message = "Phone is required")
    @field:Pattern(
        regexp = "^07[789]\\d{7}$",
        message = "Phone number must be a valid 10-digit Jordanian number starting with 077, 078, or 079"
    )
    val phone: String
)
