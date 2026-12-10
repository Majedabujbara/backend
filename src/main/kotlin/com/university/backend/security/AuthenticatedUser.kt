package com.university.backend.security

import java.security.Principal

interface AuthenticatedUser {
    val userId: Long
    val email: String
    val role: String
    val cafeteriaId: Int?

    fun hasRole(roleName: String): Boolean =
        role.equals(roleName, ignoreCase = true)
}

data class JwtAuthenticatedUser(
    override val userId: Long,
    override val email: String,
    override val role: String,
    override val cafeteriaId: Int?
) : AuthenticatedUser, Principal {

    init {
        require(userId > 0) { "userId must be positive" }
        require(email.isNotBlank()) { "email must not be blank" }
        require(role.isNotBlank()) { "role must not be blank" }
        require(cafeteriaId == null || cafeteriaId > 0) { "cafeteriaId must be positive" }
    }

    override fun getName(): String = email
}