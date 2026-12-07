package com.university.backend.person.dtos

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class ChangePasswordRequest(

    @field:NotBlank(message = "Current password is required")
    @field:Size(min = 1, max = 100, message = "Current password must not exceed 100 characters")
    val currentPassword: String,

    @field:NotBlank(message = "New password is required")
    @field:Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @field:Pattern(
        regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*_`?]).{8,}$",
        message = "Password must be at least 8 characters, include at least 1 uppercase letter, 1 digit, and 1 special character"
    )
    val newPassword: String,

    @field:NotBlank(message = "Confirm password is required")
    @field:Size(min = 8, max = 100, message = "Confirm password must be between 8 and 100 characters")
    val confirmPassword: String
)