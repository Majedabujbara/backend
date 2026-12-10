package com.university.backend.person

import com.university.backend.exceptions.UserNotFoundException
import com.university.backend.person.dtos.UserResponse
import com.university.backend.session.SessionRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

@Service
class UserService(
    private val personRepository: PersonRepository,
    private val passwordEncoder: PasswordEncoder,
    private val sessionRepository: SessionRepository
) {

    @Transactional
    fun edit(
        personId: Long,
        fullName: String,
        phone: String,
        email: String
    ): Person {
        val person = personRepository.findByIdAndDeletedAtIsNull(personId)
            .orElseThrow {
                UserNotFoundException("User with ID $personId not found")
            }

        val normalizedEmail = email.trim().lowercase()
        val roleName = person.role?.roleName.orEmpty()

        if (roleName.equals("EMPLOYEE", ignoreCase = true) && !normalizedEmail.endsWith("@emp.com")) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Employee email must end with @emp.com"
            )
        }

        if (roleName.equals("CUSTOMER", ignoreCase = true) &&
            (normalizedEmail.endsWith("@emp.com") || normalizedEmail.endsWith("@admin.com"))
        ) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Customer email cannot end with @emp.com or @admin.com"
            )
        }

        if (personRepository.existsByEmailIgnoreCaseAndIdNotAndDeletedAtIsNull(normalizedEmail, personId)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already exists"
            )
        }

        person.fullName = fullName.trim()
        person.phone = phone.trim()
        person.email = normalizedEmail

        return personRepository.save(person)
    }

    @Transactional
    fun changePassword(
        email: String,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        val person = personRepository.findByEmailAndDeletedAtIsNull(email.trim().lowercase())
            .orElseThrow {
                UserNotFoundException("User not found")
            }

        if (!passwordEncoder.matches(currentPassword, person.hashPassword)) {
            throw IllegalArgumentException("Current password is incorrect")
        }

        if (newPassword != confirmPassword) {
            throw IllegalArgumentException("Passwords do not match")
        }

        if (currentPassword == newPassword) {
            throw IllegalArgumentException("New password must be different")
        }

        person.hashPassword = passwordEncoder.encode(newPassword)
            ?: throw IllegalStateException("Password encoding failed")

        personRepository.save(person)
    }

    @Transactional(readOnly = true)
    fun getUserById(id: Long): UserResponse {
        val person = personRepository.findByIdAndDeletedAtIsNull(id).orElseThrow {
            UserNotFoundException("User with ID $id not found")
        }

        return UserResponse(
            personId = requireNotNull(person.id),
            fullName = person.fullName,
            email = person.email,
            phone = person.phone,
            roleName = person.role?.roleName ?: "UNKNOWN"
        )
    }

    @Transactional(readOnly = true)
    fun getAllUsers(): List<UserResponse> {
        return personRepository.findAll().filter { it.deletedAt == null }.map {
            UserResponse(
                personId = requireNotNull(it.id),
                fullName = it.fullName,
                email = it.email,
                phone = it.phone,
                roleName = it.role?.roleName ?: "UNKNOWN"
            )
        }
    }

    @Transactional
    fun deleteUserById(id: Long) {
        val person = personRepository.findByIdAndDeletedAtIsNull(id).orElseThrow {
            UserNotFoundException("User with ID $id not found")
        }

        val roleName = person.role?.roleName.orEmpty()
        if (roleName.equals("ADMIN", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account cannot be deleted")
        }

        person.deletedAt = LocalDateTime.now()
        personRepository.save(person)
        sessionRepository.deleteAll(sessionRepository.findAllByPerson_Id(id))
    }
}