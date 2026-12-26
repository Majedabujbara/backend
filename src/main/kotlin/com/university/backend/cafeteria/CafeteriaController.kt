package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.CustomerMenuResponse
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

    // الأدمن يعرض جميع الكافيتريات الفعالة
    @GetMapping("/api/admin/cafeterias")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAllAdminCafeterias(): List<Cafeteria> {
        return cafeteriaService.getAllCafeterias()
    }

    // الأدمن يعرض تفاصيل كافيتريا محددة مع موظفيها الفعالين
    @GetMapping("/api/admin/cafeterias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    fun getAdminCafeteriaById(@PathVariable id: Int): CafeteriaDetailResponse {
        return cafeteriaService.getCafeteriaById(id)
    }

    // الأدمن ينشئ كافيتريا جديدة
    @PostMapping("/api/admin/cafeterias")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    fun createCafeteria(@Valid @RequestBody request: CreateCafeteriaRequest): Cafeteria {
        return cafeteriaService.createCafeteria(request)
    }

    // الأدمن يعدّل بيانات كافيتريا قائمة
    @PutMapping("/api/admin/cafeterias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    fun updateCafeteria(
        @PathVariable id: Int,
        @Valid @RequestBody request: UpdateCafeteriaRequest
    ): Cafeteria {
        return cafeteriaService.updateCafeteria(id, request)
    }

    // الأدمن يوقف استقبال طلبات جديدة على كافيتريا (تبقى ظاهرة كمتوقفة للعملاء)
    @PostMapping("/api/admin/cafeterias/{id}/pause")
    @PreAuthorize("hasRole('ADMIN')")
    fun pauseCafeteria(@PathVariable id: Int): Cafeteria {
        return cafeteriaService.pauseCafeteria(id)
    }

    // الأدمن يستأنف استقبال الطلبات على كافيتريا متوقفة
    @PostMapping("/api/admin/cafeterias/{id}/resume")
    @PreAuthorize("hasRole('ADMIN')")
    fun resumeCafeteria(@PathVariable id: Int): Cafeteria {
        return cafeteriaService.resumeCafeteria(id)
    }

    // الأدمن يحذف كافيتريا حذفاً ناعماً مع تعطيل موظفيها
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

    // العميل يعرض منيو الكافيتريا المختارة (سيُستكمل إرجاع الأصناف المتوفرة quantity > 0 دون الكمية الدقيقة)
    @GetMapping("/api/customer/cafeterias/{cafeteriaId}/menu")
    @PreAuthorize("hasRole('CUSTOMER')")
    fun getCustomerCafeteriaMenu(@PathVariable cafeteriaId: Int): CustomerMenuResponse {
        return cafeteriaService.getCustomerMenu(cafeteriaId)
    }
}