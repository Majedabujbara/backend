package com.university.backend.seed

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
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
    private val cafeteriaRepository: CafeteriaRepository,
    private val passwordEncoder: PasswordEncoder
) : CommandLineRunner {

    private data class CafeteriaSeedData(
        val name: String,
        val phone: String
    )

    private data class EmployeeSeedData(
        val fullName: String,
        val phone: String,
        val email: String,
        val password: String,
        val cafeteriaName: String
    )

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

    private fun seedCafeterias(): Map<String, Cafeteria> {
        val seedList = listOf(
            CafeteriaSeedData(name = "Main Campus Cafeteria", phone = "0798765432"),
            CafeteriaSeedData(name = "Engineering Cafeteria", phone = "0781234567")
        )

        val resultMap = mutableMapOf<String, Cafeteria>()

        seedList.forEach { item ->
            val cafeteria = cafeteriaRepository.findByName(item.name)
                ?: cafeteriaRepository.save(
                    Cafeteria(
                        name = item.name,
                        phone = item.phone
                    )
                )
            resultMap[item.name] = cafeteria
        }

        return resultMap
    }

    private fun seedAdminUser() {
        val adminEmail = "admin.seed@admin.com"

        if (personRepository.findByEmail(adminEmail).isPresent) {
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
        }

        personRepository.save(adminUser)
    }
}