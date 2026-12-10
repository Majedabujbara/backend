package com.university.backend.person.dtos

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

/** Body of PUT /api/users/me: a user updates their own name and phone (not their email). */
data class UpdateProfileRequest(

    @field:NotBlank(message = "Full name is required")
    @field:Size(min = 5, max = 75, message = "Full name must be between 5 and 75 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]{2,}(?: [A-Za-z\\u0600-\\u06FF]{2,})+$",
        message = "Full name must include at least first and last name (at least 2 letters each, letters only, separated by a single space)"
    )
    val fullName: String,

    @field:NotBlank(message = "Phone is required")
    @field:Size(min = 10, max = 10, message = "Phone number must be exactly 10 digits")
    @field:Pattern(
        regexp = "^07[789]\\d{7}$",
        message = "Phone number must be a valid 10-digit Jordanian number starting with 077, 078, or 079"
    )
    val phone: String
)