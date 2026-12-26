package com.university.backend.cafeteria.dtos

import java.time.LocalDateTime

data class CafeteriaEmployeeSummary(
    val id: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val roleName: String
)

data class CafeteriaDetailResponse(
    val cafeteriaId: Int,
    val name: String,
    val phone: String,
    val createdAt: LocalDateTime,
    val employees: List<CafeteriaEmployeeSummary>,
    val pausedAt: LocalDateTime? = null
)