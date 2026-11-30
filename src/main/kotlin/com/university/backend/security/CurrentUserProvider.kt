package com.university.backend.security

import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component

interface CurrentUserProvider {

    fun currentUserOrNull(): AuthenticatedUser?

    fun currentUser(): AuthenticatedUser =
        currentUserOrNull()
            ?: throw AuthenticationCredentialsNotFoundException(
                "No authenticated user"
            )

    val userId: Long
        get() = currentUser().userId

    val role: String
        get() = currentUser().role

    val cafeteriaId: Int?
        get() = currentUser().cafeteriaId

    fun requireCafeteriaId(): Int =
        cafeteriaId
            ?: throw AccessDeniedException(
                "User is not assigned to a cafeteria"
            )
}

@Component
class SecurityContextCurrentUserProvider : CurrentUserProvider {

    override fun currentUserOrNull(): AuthenticatedUser? =
        SecurityContextHolder.getContext()
            .authentication
            ?.principal as? AuthenticatedUser
}