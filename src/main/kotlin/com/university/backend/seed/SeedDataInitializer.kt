package com.university.backend.seed

import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.roles.Role
import com.university.backend.roles.RoleRepository
import org.springframework.boot.CommandLineRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class SeedDataInitializer(
    private val roleRepository: RoleRepository,
    private val personRepository: PersonRepository,
    private val passwordEncoder: PasswordEncoder
) : CommandLineRunner {

    @Transactional
    override fun run(vararg args: String) {
        seedRoles()
        seedAdminUser()
    }

    private fun seedRoles() {
        val requiredRoles = listOf("ADMIN", "EMPLOYEE", "CUSTOMER")

        requiredRoles.forEach { roleName ->
            if (roleRepository.findByRoleName(roleName) == null) {
                val role = Role().apply {
                    this.roleName = roleName
                }
                roleRepository.save(role)
            }
        }
    }

    private fun seedAdminUser() {
        val adminEmail = "admin.seed@admin.com"

        if (personRepository.findByEmailAndDeletedAtIsNull(adminEmail).isPresent) {
            return
        }

        val adminRole = roleRepository.findByRoleName("ADMIN")
            ?: throw IllegalStateException("Role ADMIN not found")

        val encodedPassword = passwordEncoder.encode("Admin@123")
            ?: throw IllegalStateException("Failed to encode admin password")

        val adminUser = Person().apply {
            fullName = "System Admin"
            phone = "065000001"
            email = adminEmail
            hashPassword = encodedPassword
            role = adminRole
            cafeteria = null
            deletedAt = null
        }

        personRepository.save(adminUser)
    }
}