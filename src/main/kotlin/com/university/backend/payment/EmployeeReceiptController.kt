package com.university.backend.payment

import com.university.backend.payment.dtos.EmployeeReceiptResponse
import com.university.backend.security.CurrentUserProvider
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/receipts")
@PreAuthorize("hasRole('EMPLOYEE')")
class EmployeeReceiptController(
    private val employeeReceiptService: EmployeeReceiptService,
    private val currentUserProvider: CurrentUserProvider
) {

    // The cafeteria always comes from the logged-in employee's token,
    // so an employee can only see their own cafeteria's receipts.
    @GetMapping
    fun getEmployeeReceipts(): ResponseEntity<List<EmployeeReceiptResponse>> {
        val receipts = employeeReceiptService.getReceiptsForEmployee(currentUserProvider.requireCafeteriaId())
        return ResponseEntity.ok(receipts)
    }
}
