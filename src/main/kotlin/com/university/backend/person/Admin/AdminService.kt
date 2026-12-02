package com.university.backend.person.Admin

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CafeteriaEmployeeSummary
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.InvalidEmployeeRoleException
import com.university.backend.exceptions.UserNotFoundException
import com.university.backend.person.Admin.dtos.AssignCafeteriaRequest
import com.university.backend.person.Admin.dtos.CreateCustomerRequest
import com.university.backend.person.Admin.dtos.CreateEmployeeRequest
import com.university.backend.person.Admin.dtos.EmployeeResponse
import com.university.backend.person.Admin.dtos.UpdateCustomerRequest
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
        if (!normalizedEmail.endsWith("@emp.com")) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee email must end with @emp.com")
        }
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
        if (!normalizedEmail.endsWith("@emp.com")) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee email must end with @emp.com")
        }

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

        if (employee.cafeteria?.cafeteriaId == targetCafeteriaId) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Employee is already assigned to cafeteria with id: $targetCafeteriaId"
            )
        }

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
            .map { it.toUserResponse() }
    }

    @Transactional(readOnly = true)
    fun getCustomerById(customerId: Long): UserResponse {
        val customer = requireActiveCustomer(customerId)
        return customer.toUserResponse()
    }

    @Transactional
    fun createCustomer(request: CreateCustomerRequest): UserResponse {
        val normalizedEmail = request.email.trim().lowercase()
        validateCustomerEmail(normalizedEmail)

        if (personRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already in use by an active account")
        }

        val customerRole = roleRepository.findByRoleName("CUSTOMER")
            ?: throw IllegalStateException("Role CUSTOMER not found")

        val encodedPassword = passwordEncoder.encode(request.password)
            ?: throw IllegalStateException("Failed to encode password")

        val customer = Person().apply {
            fullName = request.fullName.trim()
            email = normalizedEmail
            phone = request.phone.trim()
            hashPassword = encodedPassword
            role = customerRole
            cafeteria = null
            deletedAt = null
        }

        return personRepository.save(customer).toUserResponse()
    }

    @Transactional
    fun updateCustomer(customerId: Long, request: UpdateCustomerRequest): UserResponse {
        val customer = requireActiveCustomer(customerId)
        val normalizedEmail = request.email.trim().lowercase()
        validateCustomerEmail(normalizedEmail)

        if (personRepository.existsByEmailIgnoreCaseAndIdNotAndDeletedAtIsNull(normalizedEmail, customerId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already in use by another active account")
        }

        customer.fullName = request.fullName.trim()
        customer.email = normalizedEmail
        customer.phone = request.phone.trim()

        return personRepository.save(customer).toUserResponse()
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

    @Transactional(readOnly = true)
    fun getAllCafeterias(): List<Cafeteria> {
        return cafeteriaRepository.findAllByDeletedAtIsNull()
    }

    @Transactional(readOnly = true)
    fun getCafeteriaById(cafeteriaId: Int): CafeteriaDetailResponse {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Cafeteria with ID $cafeteriaId not found") }

        val employees = personRepository.findAllActiveByCafeteriaId(cafeteriaId)
            .filter { it.role?.roleName.equals("EMPLOYEE", ignoreCase = true) }
            .map { emp ->
                CafeteriaEmployeeSummary(
                    id = requireNotNull(emp.id),
                    fullName = emp.fullName,
                    email = emp.email,
                    phone = emp.phone,
                    roleName = emp.role?.roleName ?: "EMPLOYEE"
                )
            }

        return CafeteriaDetailResponse(
            cafeteriaId = requireNotNull(cafeteria.cafeteriaId),
            name = cafeteria.name,
            phone = cafeteria.phone,
            createdAt = cafeteria.createdAt,
            employees = employees
        )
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

    private fun validateCustomerEmail(email: String) {
        if (email.endsWith("@emp.com") || email.endsWith("@admin.com")) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Customer email cannot end with @emp.com or @admin.com"
            )
        }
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

    private fun requireActiveCustomer(customerId: Long): Person {
        val person = personRepository.findByIdAndDeletedAtIsNull(customerId)
            .orElseThrow { UserNotFoundException("Active customer not found with id: $customerId") }

        val roleName = person.role?.roleName.orEmpty()
        if (roleName.equals("ADMIN", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account cannot be modified here")
        }
        if (!roleName.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not a customer")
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

    private fun Person.toUserResponse(): UserResponse {
        return UserResponse(
            personId = requireNotNull(id),
            fullName = fullName,
            email = email,
            phone = phone,
            roleName = role?.roleName ?: "CUSTOMER"
        )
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