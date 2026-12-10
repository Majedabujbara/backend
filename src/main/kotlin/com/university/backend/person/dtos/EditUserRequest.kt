package com.university.backend.person.dtos

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class EditUserRequest(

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
    val phone: String,

    // البريد الإلكتروني: حد أقصى 50 حرفاً
    @field:NotBlank(message = "Email is required")
    @field:Size(max = 50, message = "Email must not exceed 50 characters")
    @field:Email(message = "Invalid email format")
    val email: String
)