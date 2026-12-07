package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
class CafeteriaController(
    private val cafeteriaService: CafeteriaService
) {

    // ================= ADMIN CAFETERIA MANAGEMENT (/api/admin/cafeterias) =================

    @GetMapping("/api/admin/cafeterias")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAllAdminCafeterias(): List<Cafeteria> {
        return cafeteriaService.getAllCafeterias()
    }

    @GetMapping("/api/admin/cafeterias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAdminCafeteriaById(@PathVariable id: Int): CafeteriaDetailResponse {
        return cafeteriaService.getCafeteriaById(id)
    }

    @PostMapping("/api/admin/cafeterias")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    fun createCafeteria(@Valid @RequestBody request: CreateCafeteriaRequest): Cafeteria {
        return cafeteriaService.createCafeteria(request)
    }

    @PutMapping("/api/admin/cafeterias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    fun updateCafeteria(
        @PathVariable id: Int,
        @Valid @RequestBody request: UpdateCafeteriaRequest
    ): Cafeteria {
        return cafeteriaService.updateCafeteria(id, request)
    }

    @DeleteMapping("/api/admin/cafeterias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteCafeteria(@PathVariable id: Int) {
        cafeteriaService.deleteCafeteria(id)
    }

    // ================= EMPLOYEE ASSIGNED CAFETERIA (/api/employee/cafeteria) =================

    // الموظف يعرض كافيتريته المسندة والفعالة فقط
    @GetMapping("/api/employee/cafeteria")
    @PreAuthorize("hasRole('EMPLOYEE')")
    fun getMyAssignedCafeteria(): CafeteriaDetailResponse {
        return cafeteriaService.getMyCafeteria()
    }

    // ================= CUSTOMER CAFETERIAS & MENU (/api/customer/cafeterias) =================

    // العميل يعرض الكافيتريات الفعالة فقط
    @GetMapping("/api/customer/cafeterias")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getCustomerCafeterias(): List<Cafeteria> {
        return cafeteriaService.getActiveCafeteriasForCustomer()
    }

    // العميل يعرض منيو الكافيتريا المختارة (سنربط منطق الأصناف المتوفرة quantity > 0 في مرحلة السبرينت)
    @GetMapping("/api/customer/cafeterias/{cafeteriaId}/menu")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getCustomerCafeteriaMenu(@PathVariable cafeteriaId: Int): Any {
        return cafeteriaService.getCustomerMenu(cafeteriaId)
    }
}