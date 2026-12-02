package com.university.backend.person.Admin.dtos

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CreateCustomerRequest(
    @field:NotBlank(message = "Full name is required")
    @field:Size(min = 5, max = 75, message = "Full name must be between 5 and 75 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]{2,}(?: [A-Za-z\\u0600-\\u06FF]{2,})+$",
        message = "Full name must include at least first and last name (at least 2 letters each, letters only, separated by a single space)"
    )
    val fullName: String,

    @field:NotBlank(message = "Email is required")
    @field:Size(max = 150, message = "Email must not exceed 150 characters")
    @field:Pattern(
        regexp = "^(?![A-Za-z0-9._%+-]+@(?:emp|admin)\\.com$)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
        message = "Customer email must not use @emp.com or @admin.com"
    )
    val email: String,

    @field:NotBlank(message = "Phone is required")
    @field:Size(max = 20, message = "Phone number must not exceed 20 characters")
    @field:Pattern(
        regexp = "^07[789]\\d{7}$",
        message = "Phone number must be a valid 10-digit Jordanian number starting with 077, 078, or 079"
    )
    val phone: String,

    @field:NotBlank(message = "Password is required")
    @field:Pattern(
        regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*_`?]).{8,}$",
        message = "Password must be at least 8 characters, include at least 1 uppercase letter, 1 digit, and 1 special character"
    )
    val password: String
)