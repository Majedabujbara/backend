package com.university.backend.security

import com.university.backend.person.PersonRepository
import com.university.backend.session.SessionRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Instant

@Component
class JwtAuthenticationFilter(
    private val jwtService: JwtService,
    private val personRepository: PersonRepository,
    private val sessionRepository: SessionRepository
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {

        val authHeader = request.getHeader("Authorization")

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response)
            return
        }

        val token = authHeader.substring(7)

        try {
            if (!jwtService.isAccessTokenValid(token)) {
                SecurityContextHolder.clearContext()
                filterChain.doFilter(request, response)
                return
            }

            val email = jwtService.extractUsername(token)
            val sessionId = jwtService.extractSessionId(token)
            val tokenRole = jwtService.extractRole(token)

            if (SecurityContextHolder.getContext().authentication == null) {

                val session = sessionRepository.findById(sessionId)
                    .orElse(null)

                if (session == null ||
                    session.revoked ||
                    !session.expiresAt.isAfter(Instant.now()) ||
                    session.accessTokenId != jwtService.extractTokenId(token)
                ) {
                    SecurityContextHolder.clearContext()
                    filterChain.doFilter(request, response)
                    return
                }

                val person = personRepository.findByEmailAndDeletedAtIsNull(email)
                    .orElse(null)

                if (person == null || session.person.id != person.id) {
                    SecurityContextHolder.clearContext()
                    filterChain.doFilter(request, response)
                    return
                }

                val roleName = person.role?.roleName

                if (roleName == null || roleName != tokenRole) {
                    SecurityContextHolder.clearContext()
                    filterChain.doFilter(request, response)
                    return
                }

                val authorities = listOf(
                    SimpleGrantedAuthority("ROLE_$tokenRole")
                )

                val currentUser = JwtAuthenticatedUser(
                    userId = requireNotNull(person.id),
                    email = person.email,
                    role = tokenRole,
                    cafeteriaId = person.cafeteria?.cafeteriaId
                )

                val authentication =
                    UsernamePasswordAuthenticationToken(
                        currentUser,
                        null,
                        authorities
                    )

                SecurityContextHolder.getContext().authentication =
                    authentication
            }

        } catch (e: Exception) {
            SecurityContextHolder.clearContext()
            logger.warn("JWT authentication failed", e)
        }

        filterChain.doFilter(request, response)
    }
}