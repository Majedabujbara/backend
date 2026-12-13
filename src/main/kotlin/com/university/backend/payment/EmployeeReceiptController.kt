package com.university.backend.payment

import com.university.backend.security.CurrentUserProvider
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/receipts")
class EmployeeReceiptController(
    private val employeeReceiptService: EmployeeReceiptService,
    private val currentUserProvider: CurrentUserProvider
) {

    @GetMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun getEmployeeReceipts(
        @RequestParam(required = false) cafeteriaId: Int?
    ): ResponseEntity<List<EmployeeReceiptResponse>> {
        val employeeCafeteriaId = currentUserProvider.requireCafeteriaId()
        val receipts = employeeReceiptService.getReceiptsForEmployee(
            employeeCafeteriaId = employeeCafeteriaId,
            requestedCafeteriaId = cafeteriaId
        )
        return ResponseEntity.ok(receipts)
    }
}