package com.university.backend.registration.dtos

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterRequest(

    @field:NotBlank(message = "Full name is required")
    @field:Size(min = 5, max = 30, message = "Full name must be between 5 and 30 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]{2,}(?: [A-Za-z\\u0600-\\u06FF]{2,})+$",
        message = "Full name must include at least first and last name (at least 2 letters each, letters only, separated by a single space)"
    )
    val fullName: String,

    @field:NotBlank(message = "Phone number is required")
    @field:Size(min = 10, max = 10, message = "Phone number must be exactly 10 digits")
    @field:Pattern(
        regexp = "^07[789]\\d{7}$",
        message = "Phone number must be a valid 10-digit Jordanian number starting with 077, 078, or 079"
    )
    val phone: String,

    @field:NotBlank(message = "Email is required")
    @field:Size(max = 35, message = "Email must not exceed 35 characters")
    @field:Email(message = "Invalid email format")
    @field:Pattern(
        regexp = "^(?![a-z0-9._%+-]+@(?:emp|admin)\\.com$)[a-z0-9][a-z0-9._%+-]{1,30}@(?:gmail\\.com|yahoo\\.com|outlook\\.com|hotmail\\.com|icloud\\.com|[a-z0-9-]+\\.edu(?:\\.[a-z]{2,3})?)$",
        message = "Email must be lowercase, use a valid customer domain (e.g., @gmail.com), and cannot end with @emp.com or @admin.com"
    )
    val email: String,

    @field:NotBlank(message = "Password is required")
    @field:Size(min = 8, max = 35, message = "Password must be between 8 and 35 characters")
    @field:Pattern(
        regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*_`?]).{8,}$",
        message = "Password must be at least 8 characters, include at least 1 uppercase letter, 1 digit, and 1 special character"
    )
    val password: String
)