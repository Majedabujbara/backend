package com.university.backend.person.Admin

import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.InvalidEmployeeRoleException
import com.university.backend.exceptions.UserNotFoundException
import com.university.backend.person.Admin.dtos.AssignCafeteriaRequest
import com.university.backend.person.Admin.dtos.CreateEmployeeRequest
import com.university.backend.person.Admin.dtos.EmployeeResponse
import com.university.backend.person.Admin.dtos.UpdateEmployeeRequest
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.person.dtos.UserResponse
import com.university.backend.roles.RoleRepository
import com.university.backend.session.SessionRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

@Service
class AdminService(
    private val personRepository: PersonRepository,
    private val cafeteriaRepository: CafeteriaRepository,
    private val roleRepository: RoleRepository,
    private val passwordEncoder: PasswordEncoder,
    private val sessionRepository: SessionRepository
) {

    @Transactional(readOnly = true)
    fun getAllEmployees(): List<EmployeeResponse> {
        return personRepository.findAllActiveByRoleName("EMPLOYEE")
            .map { it.toEmployeeResponse() }
    }

    @Transactional(readOnly = true)
    fun getEmployeeById(employeeId: Long): EmployeeResponse {
        val person = requireActiveEmployee(employeeId)
        return person.toEmployeeResponse()
    }

    @Transactional
    fun createEmployee(request: CreateEmployeeRequest): EmployeeResponse {
        val normalizedEmail = request.email.trim().lowercase()
        if (personRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already in use by an active account")
        }

        val cafeteriaId = request.cafeteriaId
            ?: throw IllegalArgumentException("cafeteriaId is required")

        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Active cafeteria not found with id: $cafeteriaId") }

        val employeeRole = roleRepository.findByRoleName("EMPLOYEE")
            ?: throw IllegalStateException("Role EMPLOYEE not found")

        val encodedPassword = passwordEncoder.encode(request.password)
            ?: throw IllegalStateException("Failed to encode password")

        val employee = Person().apply {
            fullName = request.fullName.trim()
            email = normalizedEmail
            phone = request.phone.trim()
            hashPassword = encodedPassword
            role = employeeRole
            this.cafeteria = cafeteria
            deletedAt = null
        }

        return personRepository.save(employee).toEmployeeResponse()
    }

    @Transactional
    fun updateEmployee(employeeId: Long, request: UpdateEmployeeRequest): EmployeeResponse {
        val employee = requireActiveEmployee(employeeId)
        val normalizedEmail = request.email.trim().lowercase()

        if (personRepository.existsByEmailIgnoreCaseAndIdNotAndDeletedAtIsNull(normalizedEmail, employeeId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already in use by another active account")
        }

        employee.fullName = request.fullName.trim()
        employee.email = normalizedEmail
        employee.phone = request.phone.trim()

        return personRepository.save(employee).toEmployeeResponse()
    }

    @Transactional
    fun assignCafeteria(employeeId: Long, request: AssignCafeteriaRequest): EmployeeResponse {
        val employee = requireActiveEmployee(employeeId)

        val targetCafeteriaId = request.cafeteriaId
            ?: throw IllegalArgumentException("cafeteriaId is required")

        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(targetCafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Active cafeteria not found with id: $targetCafeteriaId") }

        employee.cafeteria = cafeteria
        return personRepository.save(employee).toEmployeeResponse()
    }

    @Transactional
    fun softDeleteEmployee(employeeId: Long) {
        val employee = requireActiveEmployee(employeeId)
        softDeleteAccountInternal(employee)
    }

    @Transactional(readOnly = true)
    fun getAllCustomers(): List<UserResponse> {
        return personRepository.findAllActiveByRoleName("CUSTOMER")
            .map {
                UserResponse(
                    personId = requireNotNull(it.id),
                    fullName = it.fullName,
                    email = it.email,
                    phone = it.phone,
                    roleName = it.role?.roleName ?: "CUSTOMER"
                )
            }
    }

    @Transactional
    fun softDeleteCustomer(customerId: Long) {
        val customer = personRepository.findByIdAndDeletedAtIsNull(customerId)
            .orElseThrow { UserNotFoundException("Customer not found with id: $customerId") }

        val roleName = customer.role?.roleName.orEmpty()
        if (roleName.equals("ADMIN", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account cannot be deleted")
        }
        if (!roleName.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not a customer")
        }

        softDeleteAccountInternal(customer)
    }

    @Transactional
    fun softDeleteCafeteriaWithEmployees(cafeteriaId: Int) {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Active cafeteria not found with id: $cafeteriaId") }

        val now = LocalDateTime.now()
        val assignedEmployees = personRepository.findAllActiveByCafeteriaId(cafeteriaId)

        assignedEmployees.forEach { employee ->
            val roleName = employee.role?.roleName.orEmpty()
            if (!roleName.equals("ADMIN", ignoreCase = true)) {
                softDeleteAccountInternal(employee, now)
            }
        }

        cafeteria.deletedAt = now
        cafeteriaRepository.save(cafeteria)
    }

    private fun requireActiveEmployee(employeeId: Long): Person {
        val person = personRepository.findByIdAndDeletedAtIsNull(employeeId)
            .orElseThrow { UserNotFoundException("Active employee not found with id: $employeeId") }

        val roleName = person.role?.roleName
        if (roleName == null || !roleName.equals("EMPLOYEE", ignoreCase = true)) {
            throw InvalidEmployeeRoleException(employeeId, roleName ?: "NONE")
        }
        return person
    }

    private fun softDeleteAccountInternal(person: Person, timestamp: LocalDateTime = LocalDateTime.now()) {
        val roleName = person.role?.roleName.orEmpty()
        if (roleName.equals("ADMIN", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account cannot be modified or deleted")
        }

        person.deletedAt = timestamp
        personRepository.save(person)

        person.id?.let { id ->
            sessionRepository.deleteAll(sessionRepository.findAllByPerson_Id(id))
        }
    }

    private fun Person.toEmployeeResponse(): EmployeeResponse {
        return EmployeeResponse(
            id = this.id ?: 0L,
            fullName = this.fullName,
            email = this.email,
            phone = this.phone,
            roleName = this.role?.roleName ?: "EMPLOYEE",
            cafeteriaId = this.cafeteria?.cafeteriaId,
            cafeteriaName = this.cafeteria?.name
        )
    }
}