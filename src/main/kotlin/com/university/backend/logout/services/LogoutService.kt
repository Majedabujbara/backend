package com.university.backend.logout.services

import com.university.backend.person.PersonRepository
import com.university.backend.session.SessionRepository
import com.university.backend.token.BlacklistedToken
import com.university.backend.token.BlacklistedTokenRepository
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class LogoutService(
    private val blacklistedTokenRepository: BlacklistedTokenRepository,
    private val sessionRepository: SessionRepository,
    private val personRepository: PersonRepository
) {
    @Transactional
    fun logout(authHeader: String?): String {
        if (authHeader.isNullOrBlank() || !authHeader.startsWith("Bearer ")) {
            throw IllegalArgumentException("Missing or invalid Authorization header")
        }

        val token = authHeader.substring(7).trim()

        if (!blacklistedTokenRepository.existsByToken(token)) {
            val blacklistedToken = BlacklistedToken(
                token = token,
                expiresAt = Instant.now().plus(24, ChronoUnit.HOURS)
            )
            blacklistedTokenRepository.save(blacklistedToken)
        }

        val email = SecurityContextHolder.getContext().authentication?.name
        if (!email.isNullOrBlank()) {
            // Only the active account: a deleted account may share the same email.
            personRepository.findByEmailAndDeletedAtIsNull(email).ifPresent { person ->
                val personId = person.id
                if (personId != null) {
                    sessionRepository.findByPerson_IdAndRevokedFalse(personId).ifPresent { session ->
                        session.revoked = true
                        sessionRepository.save(session)
                    }
                }
            }
        }

        return "Logout successful"
    }
}