package com.university.backend.person.Admin.dtos

import jakarta.validation.constraints.*

data class UpdateEmployeeRequest(
    @field:NotBlank(message = "Full name is required")
    @field:Size(min = 5, max = 30, message = "Full name must be between 5 and 30 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]{2,}(?: [A-Za-z\\u0600-\\u06FF]{2,})+$",
        message = "Full name must include at least first and last name (at least 2 letters each, letters only, separated by a single space)"
    )
    val fullName: String,

    @field:NotBlank(message = "Email is required")
    @field:Size(max = 35, message = "Email must not exceed 35 characters")
    @field:Email(message = "Invalid email format")
    @field:Pattern(
        regexp = "^(?=[a-z0-9._%+-]*[a-z])[a-z0-9._%+-]+@emp\\.com$",
        message = "Employee email must be lowercase, contain at least one letter before @, and end with @emp.com"
    )
    val email: String,

    @field:NotBlank(message = "Phone is required")
    @field:Size(min = 10, max = 10, message = "Phone number must be exactly 10 digits")
    @field:Pattern(regexp = "^07[789]\\d{7}$", message = "Phone must be a valid Jordanian mobile number")
    val phone: String
)