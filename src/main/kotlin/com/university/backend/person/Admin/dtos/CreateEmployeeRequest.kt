package com.university.backend.person.Admin.dtos

import jakarta.validation.constraints.*

data class CreateEmployeeRequest(
    @field:NotBlank(message = "Full name is required")
    @field:Size(min = 3, max = 75, message = "Full name must be between 3 and 75 characters")
    val fullName: String,

    @field:NotBlank(message = "Email is required")
    @field:Email(message = "Invalid email format")
    @field:Pattern(
        regexp = "^[A-Za-z0-9._%+-]+@emp\\.com$",
        message = "Employee email must end with @emp.com"
    )
    val email: String,

    @field:NotBlank(message = "Phone is required")
    @field:Pattern(regexp = "^07[789]\\d{7}$", message = "Phone must be a valid Jordanian mobile number")
    val phone: String,

    @field:NotBlank(message = "Password is required")
    @field:Size(min = 8, message = "Password must be at least 8 characters")
    val password: String,

    @field:NotNull(message = "cafeteriaId is required")
    @field:Positive(message = "cafeteriaId must be positive")
    val cafeteriaId: Int?
)