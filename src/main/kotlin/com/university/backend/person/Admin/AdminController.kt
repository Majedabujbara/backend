package com.university.backend.person.Admin

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.person.Admin.dtos.AssignCafeteriaRequest
import com.university.backend.person.Admin.dtos.CreateCustomerRequest
import com.university.backend.person.Admin.dtos.CreateEmployeeRequest
import com.university.backend.person.Admin.dtos.EmployeeResponse
import com.university.backend.person.Admin.dtos.UpdateCustomerRequest
import com.university.backend.person.Admin.dtos.UpdateEmployeeRequest
import com.university.backend.person.dtos.UserResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
class AdminController(
    private val adminService: AdminService
) {

    @GetMapping("/employees")
    fun getAllEmployees(): ResponseEntity<List<EmployeeResponse>> {
        return ResponseEntity.ok(adminService.getAllEmployees())
    }

    @GetMapping("/employees/{employeeId}")
    fun getEmployeeById(@PathVariable employeeId: Long): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.ok(adminService.getEmployeeById(employeeId))
    }

    @PostMapping("/employees")
    fun createEmployee(@Valid @RequestBody request: CreateEmployeeRequest): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createEmployee(request))
    }

    @PutMapping("/employees/{employeeId}")
    fun updateEmployee(
        @PathVariable employeeId: Long,
        @Valid @RequestBody request: UpdateEmployeeRequest
    ): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.ok(adminService.updateEmployee(employeeId, request))
    }

    @PutMapping("/employees/{employeeId}/cafeteria")
    fun assignCafeteria(
        @PathVariable employeeId: Long,
        @Valid @RequestBody request: AssignCafeteriaRequest
    ): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.ok(adminService.assignCafeteria(employeeId, request))
    }

    @DeleteMapping("/employees/{employeeId}")
    fun deleteEmployee(@PathVariable employeeId: Long): ResponseEntity<Void> {
        adminService.softDeleteEmployee(employeeId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/customers")
    fun getAllCustomers(): ResponseEntity<List<UserResponse>> {
        return ResponseEntity.ok(adminService.getAllCustomers())
    }

    @GetMapping("/customers/{customerId}")
    fun getCustomerById(@PathVariable customerId: Long): ResponseEntity<UserResponse> {
        return ResponseEntity.ok(adminService.getCustomerById(customerId))
    }

    @PostMapping("/customers")
    fun createCustomer(@Valid @RequestBody request: CreateCustomerRequest): ResponseEntity<UserResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createCustomer(request))
    }

    @PutMapping("/customers/{customerId}")
    fun updateCustomer(
        @PathVariable customerId: Long,
        @Valid @RequestBody request: UpdateCustomerRequest
    ): ResponseEntity<UserResponse> {
        return ResponseEntity.ok(adminService.updateCustomer(customerId, request))
    }

    @DeleteMapping("/customers/{customerId}")
    fun deleteCustomer(@PathVariable customerId: Long): ResponseEntity<Void> {
        adminService.softDeleteCustomer(customerId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/cafeterias")
    fun getAllCafeterias(): ResponseEntity<List<Cafeteria>> {
        return ResponseEntity.ok(adminService.getAllCafeterias())
    }

    @GetMapping("/cafeterias/{cafeteriaId}")
    fun getCafeteriaById(@PathVariable cafeteriaId: Int): ResponseEntity<CafeteriaDetailResponse> {
        return ResponseEntity.ok(adminService.getCafeteriaById(cafeteriaId))
    }

    @DeleteMapping("/cafeterias/{cafeteriaId}")
    fun deleteCafeteria(@PathVariable cafeteriaId: Int): ResponseEntity<Void> {
        adminService.softDeleteCafeteriaWithEmployees(cafeteriaId)
        return ResponseEntity.noContent().build()
    }
}