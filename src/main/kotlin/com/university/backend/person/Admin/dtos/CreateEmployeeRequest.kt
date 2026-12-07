package com.university.backend.person.Admin.dtos

import jakarta.validation.constraints.*

data class CreateEmployeeRequest(
    // الاسم الكامل للموظف: بين 5 و 75 حرفاً (أحرف عربية أو إنجليزية فقط)
    @field:NotBlank(message = "Full name is required")
    @field:Size(min = 5, max = 75, message = "Full name must be between 5 and 75 characters")
    @field:Pattern(
        regexp = "^[A-Za-z\\u0600-\\u06FF]{2,}(?: [A-Za-z\\u0600-\\u06FF]{2,})+$",
        message = "Full name must include at least first and last name (at least 2 letters each, letters only, separated by a single space)"
    )
    val fullName: String,

    // بريد الموظف: حد أقصى 50 حرفاً ويجب أن ينتهي بـ @emp.com
    @field:NotBlank(message = "Email is required")
    @field:Size(max = 50, message = "Email must not exceed 50 characters")
    @field:Email(message = "Invalid email format")
    @field:Pattern(
        regexp = "^[A-Za-z0-9._%+-]+@emp\\.com$",
        message = "Employee email must end with @emp.com"
    )
    val email: String,

    @field:NotBlank(message = "Phone is required")
    @field:Size(min = 10, max = 10, message = "Phone number must be exactly 10 digits")
    @field:Pattern(regexp = "^07[789]\\d{7}$", message = "Phone must be a valid Jordanian mobile number")
    val phone: String,

    @field:NotBlank(message = "Password is required")
    @field:Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @field:Pattern(
        regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*_`?]).{8,}$",
        message = "Password must be at least 8 characters, include at least 1 uppercase letter, 1 digit, and 1 special character"
    )
    val password: String,

    // معرف الكافيتريا المسندة للموظف: مطلوب وموجب
    @field:NotNull(message = "cafeteriaId is required")
    @field:Positive(message = "cafeteriaId must be positive")
    val cafeteriaId: Int?
)