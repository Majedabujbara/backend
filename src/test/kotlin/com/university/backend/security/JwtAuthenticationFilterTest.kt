package com.university.backend.security

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.config.JwtProperties
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.roles.Role
import com.university.backend.session.Session
import com.university.backend.session.SessionRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import java.time.Instant
import java.util.Base64
import java.util.Optional

/** Real JwtService (real signed tokens), database repositories mocked. */
class JwtAuthenticationFilterTest {

    private val jwtService = JwtService(
        JwtProperties(secret = Base64.getEncoder().encodeToString(ByteArray(32) { 7 }))
    )
    private val personRepository = mock(PersonRepository::class.java)
    private val sessionRepository = mock(SessionRepository::class.java)
    private val filter = JwtAuthenticationFilter(jwtService, personRepository, sessionRepository)

    @AfterEach
    fun clearContext() = SecurityContextHolder.clearContext()

    private fun person(id: Long, email: String, roleName: String?, cafeteriaId: Int?) =
        Person().apply {
            this.id = id
            this.email = email
            this.role = roleName?.let { Role(roleName = it) }
            this.cafeteria = cafeteriaId?.let { Cafeteria(cafeteriaId = it, name = "Cafe $it") }
        }

    private fun session(
        id: Long,
        owner: Person,
        revoked: Boolean = false,
        accessTokenId: String? = null
    ) = Session().apply {
        sessionId = id
        person = owner
        this.revoked = revoked
        expiresAt = Instant.now().plusSeconds(3600)
        this.accessTokenId = accessTokenId
    }

    /**
     * Stores [p] and an active session for it; returns a real access token.
     * The token's role is the user's database role unless [tokenRole] is given.
     */
    private fun signedInAs(
        p: Person,
        sessionId: Long = 100,
        revoked: Boolean = false,
        tokenRole: String = p.role?.roleName ?: "CUSTOMER"
    ): String {
        val token = jwtService.generateAccessToken(p.email, sessionId, tokenRole)
        `when`(personRepository.findByEmailAndDeletedAtIsNull(p.email)).thenReturn(Optional.of(p))
        `when`(sessionRepository.findById(sessionId))
            .thenReturn(Optional.of(session(sessionId, p, revoked, jwtService.extractTokenId(token))))
        return token
    }

    /** Runs the filter and returns the Authentication seen by the next filter in the chain. */
    private fun runFilter(authorization: String?): Authentication? {
        val request = MockHttpServletRequest("GET", "/api/auth/me")
        authorization?.let { request.addHeader("Authorization", it) }
        val chain = MockFilterChain()

        filter.doFilter(request, MockHttpServletResponse(), chain)

        assertThat(chain.request).describedAs("request must always continue down the chain").isNotNull()
        return SecurityContextHolder.getContext().authentication
    }

    @Test
    fun `employee token - principal has user id, role and cafeteria id`() {
        val token = signedInAs(person(15, "emp1.eng@emp.com", "EMPLOYEE", 2))

        val auth = runFilter("Bearer $token")!!

        assertThat(auth.principal).isEqualTo(
            JwtAuthenticatedUser(userId = 15, email = "emp1.eng@emp.com", role = "EMPLOYEE", cafeteriaId = 2)
        )
        assertThat(auth.name).isEqualTo("emp1.eng@emp.com")
        assertThat(auth.authorities.map { it.authority }).containsExactly("ROLE_EMPLOYEE")
    }

    @Test
    fun `admin token - cafeteria id is null`() {
        val token = signedInAs(person(12, "admin.seed@admin.com", "ADMIN", null))

        val user = runFilter("Bearer $token")!!.principal as AuthenticatedUser

        assertThat(user.userId).isEqualTo(12L)
        assertThat(user.role).isEqualTo("ADMIN")
        assertThat(user.cafeteriaId).isNull()
    }

    @Test
    fun `no Authorization header - not authenticated`() {
        assertThat(runFilter(null)).isNull()
    }

    @Test
    fun `garbage token - not authenticated`() {
        assertThat(runFilter("Bearer not-a-jwt")).isNull()
    }

    @Test
    fun `refresh token used as access token - not authenticated`() {
        val p = person(15, "emp1.eng@emp.com", "EMPLOYEE", 2)
        signedInAs(p)

        assertThat(runFilter("Bearer ${jwtService.generateRefreshToken(p.email)}")).isNull()
    }

    @Test
    fun `revoked session - not authenticated`() {
        val token = signedInAs(person(15, "emp1.eng@emp.com", "EMPLOYEE", 2), revoked = true)

        assertThat(runFilter("Bearer $token")).isNull()
    }

    @Test
    fun `session belonging to another user - not authenticated`() {
        val owner = person(15, "emp1.eng@emp.com", "EMPLOYEE", 2)
        val other = person(99, "other@example.com", "CUSTOMER", null)
        val token = jwtService.generateAccessToken(other.email, 100, "CUSTOMER")
        `when`(personRepository.findByEmailAndDeletedAtIsNull(other.email)).thenReturn(Optional.of(other))
        `when`(sessionRepository.findById(100L))
            .thenReturn(Optional.of(session(100, owner, accessTokenId = jwtService.extractTokenId(token))))

        assertThat(runFilter("Bearer $token")).isNull()
    }

    @Test
    fun `old access token after refresh - not authenticated`() {
        val p = person(15, "emp1.eng@emp.com", "EMPLOYEE", 2)
        val oldToken = signedInAs(p)
        // A refresh issued a newer access token, so the session now stores that token's id.
        val newToken = jwtService.generateAccessToken(p.email, 100, "EMPLOYEE")
        `when`(sessionRepository.findById(100L))
            .thenReturn(Optional.of(session(100, p, accessTokenId = jwtService.extractTokenId(newToken))))

        assertThat(runFilter("Bearer $oldToken")).describedAs("old token").isNull()
        SecurityContextHolder.clearContext()
        assertThat(runFilter("Bearer $newToken")).describedAs("new token").isNotNull()
    }

    @Test
    fun `user without a role - not authenticated`() {
        val token = signedInAs(person(15, "norole@example.com", null, null))

        assertThat(runFilter("Bearer $token")).isNull()
    }

    @Test
    fun `token role differs from the user's current role - not authenticated`() {
        // e.g. an EMPLOYEE token kept after the user was changed to CUSTOMER
        val token = signedInAs(person(15, "emp1.eng@emp.com", "CUSTOMER", null), tokenRole = "EMPLOYEE")

        assertThat(runFilter("Bearer $token")).isNull()
    }

    @Test
    fun `soft deleted user - not authenticated`() {
        val p = person(15, "emp1.eng@emp.com", "EMPLOYEE", 2)
        val token = signedInAs(p)
        // a soft-deleted user is not returned by findByEmailAndDeletedAtIsNull
        `when`(personRepository.findByEmailAndDeletedAtIsNull(p.email)).thenReturn(Optional.empty())

        assertThat(runFilter("Bearer $token")).isNull()
    }
}
