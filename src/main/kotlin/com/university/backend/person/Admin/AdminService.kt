package com.university.backend.person.Admin

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CafeteriaEmployeeSummary
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.InvalidEmployeeRoleException
import com.university.backend.exceptions.UserNotFoundException
import com.university.backend.order.OrderCancellationService
import com.university.backend.order.OrderRepository
import com.university.backend.order.OrderStatus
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
    private val sessionRepository: SessionRepository,
    private val orderRepository: OrderRepository,
    private val orderCancellationService: OrderCancellationService
) {

    // عرض جميع الموظفين الفعالين
    @Transactional(readOnly = true)
    fun getAllEmployees(): List<EmployeeResponse> {
        return personRepository.findAllActiveByRoleName("EMPLOYEE")
            .map { it.toEmployeeResponse() }
    }

    // عرض تفاصيل موظف فعال بالمعرف
    @Transactional(readOnly = true)
    fun getEmployeeById(employeeId: Long): EmployeeResponse {
        val person = requireActiveEmployee(employeeId)
        return person.toEmployeeResponse()
    }

    // إنشاء موظف جديد وربطه بكافيتريا فعالة مع التحقق من البريد (@emp.com) وعدم التكرار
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

    // تعديل بيانات موظف فعال والتحقق من عدم تكرار البريد الإلكتروني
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

    // إسناد أو نقل موظف إلى كافيتريا فعالة أخرى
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

    // حذف موظف حذفاً ناعماً وإبطال جلساته
    @Transactional
    fun softDeleteEmployee(employeeId: Long) {
        val employee = requireActiveEmployee(employeeId)

        // Orders belong to the cafeteria, not to this employee: any remaining
        // employee can finish them. The only hard block is deleting the LAST
        // active employee while ACCEPTED orders still need someone to confirm
        // payment (the cafeteria would become undeletable). PENDING orders
        // never block: the customer can cancel them, a replacement employee
        // can accept them, or cafeteria deletion auto-cancels them.
        val cafeteriaId = employee.cafeteria?.cafeteriaId
        if (cafeteriaId != null) {
            // WRITE lock: waits for an order being accepted right now (its
            // accept takes the same row READ), so the count below is stable.
            cafeteriaRepository.findActiveByIdForUpdate(cafeteriaId)
            val accepted = orderRepository.countByCafeteria_CafeteriaIdAndStatus(cafeteriaId, OrderStatus.ACCEPTED)
            if (accepted > 0) {
                val activeEmployees = personRepository.findAllActiveByCafeteriaId(cafeteriaId)
                    .filter { it.role?.roleName.equals("EMPLOYEE", ignoreCase = true) }
                if (activeEmployees.size <= 1) {
                    throw ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot delete the last employee of this cafeteria while it has $accepted accepted orders"
                    )
                }
            }
        }

        softDeleteAccountInternal(employee)
    }

    // عرض جميع العملاء الفعالين للأدمن (قراءة فقط)
    @Transactional(readOnly = true)
    fun getAllCustomers(): List<UserResponse> {
        return personRepository.findAllActiveByRoleName("CUSTOMER")
            .map { it.toUserResponse() }
    }

    // عرض عميل فعال محدد للأدمن (قراءة فقط)
    @Transactional(readOnly = true)
    fun getCustomerById(customerId: Long): UserResponse {
        val customer = requireActiveCustomer(customerId)
        return customer.toUserResponse()
    }

    // حذف عميل حذفاً ناعماً وإبطال جلساته (الأدمن يحذف العملاء ناعماً فقط دون إنشاء أو تعديل)
    @Transactional
    fun softDeleteCustomer(customerId: Long) {
        // WRITE lock on the customer row: an order being created right now
        // holds it SHARE, so the counts below already include that order.
        val customer = personRepository.findByIdAndDeletedAtIsNullForUpdate(customerId)
            .orElseThrow { UserNotFoundException("Customer not found with id: $customerId") }

        val roleName = customer.role?.roleName.orEmpty()
        if (roleName.equals("ADMIN", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account cannot be deleted")
        }
        if (!roleName.equals("CUSTOMER", ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not a customer")
        }

        // ACCEPTED orders block deletion until the employee confirms payment
        // (they become COMPLETED and stop blocking). PENDING orders are
        // auto-cancelled in this same transaction, restoring stock exactly.
        val accepted = orderRepository.countByCustomer_IdAndStatus(customerId, OrderStatus.ACCEPTED)
        if (accepted > 0) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Customer cannot be deleted because they have $accepted accepted orders"
            )
        }
        val pendingOrders = orderRepository.findAllByCustomer_IdAndStatus(customerId, OrderStatus.PENDING)
        for (order in pendingOrders) {
            order.id?.let { orderCancellationService.cancelOrder(it) }
        }

        softDeleteAccountInternal(customer)
    }

    // عرض جميع الكافيتريات الفعالة للأدمن
    @Transactional(readOnly = true)
    fun getAllCafeterias(): List<Cafeteria> {
        return cafeteriaRepository.findAllByDeletedAtIsNull()
    }

    // عرض تفاصيل كافيتريا وموظفيها الفعالين للأدمن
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
            employees = employees,
            pausedAt = cafeteria.pausedAt
        )
    }

    // حذف كافيتريا حذفاً ناعماً مع الموظفين المرتبطين بها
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