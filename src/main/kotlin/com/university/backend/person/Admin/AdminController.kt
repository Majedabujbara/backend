package com.university.backend.person.Admin

import com.university.backend.person.Admin.dtos.AssignCafeteriaRequest
import com.university.backend.person.Admin.dtos.CreateEmployeeRequest
import com.university.backend.person.Admin.dtos.EmployeeResponse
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

    // ================= EMPLOYEES =================

    // عرض جميع الموظفين الفعالين
    @GetMapping("/employees")
    fun getAllEmployees(): ResponseEntity<List<EmployeeResponse>> {
        return ResponseEntity.ok(adminService.getAllEmployees())
    }

    // عرض موظف فعال محدد بالمعرف
    @GetMapping("/employees/{employeeId}")
    fun getEmployeeById(@PathVariable employeeId: Long): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.ok(adminService.getEmployeeById(employeeId))
    }

    // إنشاء موظف جديد وربطه بكافيتريا
    @PostMapping("/employees")
    fun createEmployee(@Valid @RequestBody request: CreateEmployeeRequest): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createEmployee(request))
    }

    // تعديل بيانات موظف فعال
    @PutMapping("/employees/{employeeId}")
    fun updateEmployee(
        @PathVariable employeeId: Long,
        @Valid @RequestBody request: UpdateEmployeeRequest
    ): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.ok(adminService.updateEmployee(employeeId, request))
    }

    // إسناد أو نقل موظف إلى كافيتريا فعالة
    @PutMapping("/employees/{employeeId}/cafeteria")
    fun assignCafeteria(
        @PathVariable employeeId: Long,
        @Valid @RequestBody request: AssignCafeteriaRequest
    ): ResponseEntity<EmployeeResponse> {
        return ResponseEntity.ok(adminService.assignCafeteria(employeeId, request))
    }

    // حذف موظف حذفاً ناعماً
    @DeleteMapping("/employees/{employeeId}")
    fun deleteEmployee(@PathVariable employeeId: Long): ResponseEntity<Void> {
        adminService.softDeleteEmployee(employeeId)
        return ResponseEntity.noContent().build()
    }

    // ================= CUSTOMERS (VIEW & SOFT DELETE ONLY) =================

    // الأدمن يعرض العملاء ويحذفهم ناعماً فقط؛ ولا ينشئ أو يعدّل حسابات العملاء
    @GetMapping("/customers")
    fun getAllCustomers(): ResponseEntity<List<UserResponse>> {
        return ResponseEntity.ok(adminService.getAllCustomers())
    }

    // عرض عميل فعال محدد
    @GetMapping("/customers/{customerId}")
    fun getCustomerById(@PathVariable customerId: Long): ResponseEntity<UserResponse> {
        return ResponseEntity.ok(adminService.getCustomerById(customerId))
    }

    // حذف عميل حذفاً ناعماً
    @DeleteMapping("/customers/{customerId}")
    fun deleteCustomer(@PathVariable customerId: Long): ResponseEntity<Void> {
        adminService.softDeleteCustomer(customerId)
        return ResponseEntity.noContent().build()
    }

}