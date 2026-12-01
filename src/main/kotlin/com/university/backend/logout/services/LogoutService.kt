
package com.university.backend.logout.services

import com.university.backend.security.JwtService
import com.university.backend.person.PersonRepository
import com.university.backend.session.SessionRepository
import com.university.backend.token.BlacklistedToken
import com.university.backend.token.BlacklistedTokenRepository
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class LogoutService(
    private val blacklistedTokenRepository: BlacklistedTokenRepository,
    private val jwtService: JwtService,
    private val sessionRepository: SessionRepository
) {

    private val sessionRepository: SessionRepository,
    private val personRepository: PersonRepository
) {
    @Transactional
    fun logout(authHeader: String?): String {

        if (authHeader.isNullOrBlank() || !authHeader.startsWith("Bearer ")) {
            throw IllegalArgumentException("Missing or invalid Authorization header")
        }

        val token = authHeader.substring(7).trim()

        val claims = try {
            jwtService.parseToken(token)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid or expired access token")
        }

        if (claims.get("type", String::class.java) != "access") {
            throw IllegalArgumentException("Invalid access token")
        }

        val sessionId = try {
            jwtService.extractSessionId(token)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid access token")
        }

        val session = sessionRepository.findById(sessionId)
            .orElseThrow {
                IllegalArgumentException("Session not found")
            }

        if (session.person.email != claims.subject) {
            throw IllegalArgumentException("Invalid access token")
        }

        session.revoked = true
        sessionRepository.save(session)

        if (!blacklistedTokenRepository.existsByToken(token)) {
            val expiration = claims.expiration?.toInstant()
                ?: throw IllegalArgumentException("Invalid access token")

            blacklistedTokenRepository.save(
                BlacklistedToken(
                    token = token,
                    expiresAt = expiration
                )
            )
        }

        val email = SecurityContextHolder.getContext().authentication?.name
        if (!email.isNullOrBlank()) {
            personRepository.findByEmail(email).ifPresent { person ->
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
