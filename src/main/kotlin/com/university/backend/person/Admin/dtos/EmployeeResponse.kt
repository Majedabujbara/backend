package com.university.backend.person.Admin.dtos

data class EmployeeResponse(
    val id: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val roleName: String,
    val cafeteriaId: Int?,
    val cafeteriaName: String?
)