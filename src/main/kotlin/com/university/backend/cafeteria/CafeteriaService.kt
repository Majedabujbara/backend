package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CafeteriaDetailResponse
import com.university.backend.cafeteria.dtos.CafeteriaEmployeeSummary
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.session.SessionRepository
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

@Service
class CafeteriaService(
    private val cafeteriaRepository: CafeteriaRepository,
    private val currentUserProvider: CurrentUserProvider,
    private val personRepository: PersonRepository,
    private val sessionRepository: SessionRepository
) {

    // عرض الكافيتريات الفعالة (للموظف كافيتريته فقط، ولباقي الأدوار المخولة كل الكافيتريات الفعالة)
    @Transactional(readOnly = true)
    fun getAllCafeterias(): List<Cafeteria> {
        return if (currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true)) {
            listOf(getCafeteriaEntityById(currentUserProvider.requireCafeteriaId()))
        } else {
            cafeteriaRepository.findAllByDeletedAtIsNull()
        }
    }

    // عرض تفاصيل كافيتريا محددة مع الموظفين الفعالين المرتبطين بها
    @Transactional(readOnly = true)
    fun getCafeteriaById(id: Int): CafeteriaDetailResponse {
        val cafeteria = getCafeteriaEntityById(id)
        val employees = personRepository.findAllActiveByCafeteriaId(id)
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

    // إرجاع تفاصيل الكافيتريا المسندة للموظف الحالي
    @Transactional(readOnly = true)
    fun getMyCafeteria(): CafeteriaDetailResponse {
        val assignedCafeteriaId = currentUserProvider.requireCafeteriaId()
        return getCafeteriaById(assignedCafeteriaId)
    }

    // إرجاع الكافيتريات الفعالة للعميل لاختيار كافيتريا
    @Transactional(readOnly = true)
    fun getActiveCafeteriasForCustomer(): List<Cafeteria> {
        return cafeteriaRepository.findAllByDeletedAtIsNull()
    }

    // التحقق من صلاحية الكافيتريا المختارة للعميل (سيُستكمل إرجاع الأصناف المتوفرة quantity > 0 في خطوة منيو العميل)
    @Transactional(readOnly = true)
    fun getCustomerMenu(cafeteriaId: Int): Map<String, Any> {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .orElseThrow { CafeteriaNotFoundException("Cafeteria with ID $cafeteriaId not found") }

        return mapOf(
            "cafeteriaId" to requireNotNull(cafeteria.cafeteriaId),
            "cafeteriaName" to cafeteria.name,
            "items" to emptyList<Any>()
        )
    }

    // إنشاء كافيتريا جديدة بعد التحقق من عدم تكرار الاسم أو الهاتف بين الكافيتريات الفعالة
    @Transactional
    fun createCafeteria(request: CreateCafeteriaRequest): Cafeteria {
        val name = request.name.trim()
        val phone = request.phone.trim()

        if (cafeteriaRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(name)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Cafeteria name already exists")
        }
        if (cafeteriaRepository.existsByPhoneAndDeletedAtIsNull(phone)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Cafeteria phone already exists")
        }

        return cafeteriaRepository.save(Cafeteria(name = name, phone = phone))
    }

    // تعديل بيانات كافيتريا قائمة مع التحقق من عدم التكرار مع كافيتريات فعالة أخرى
    @Transactional
    fun updateCafeteria(id: Int, request: UpdateCafeteriaRequest): Cafeteria {
        val cafeteria = getCafeteriaEntityById(id)
        val name = request.name.trim()
        val phone = request.phone.trim()

        if (cafeteriaRepository.existsByNameIgnoreCaseAndCafeteriaIdNotAndDeletedAtIsNull(name, id)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Cafeteria name already exists")
        }
        if (cafeteriaRepository.existsByPhoneAndCafeteriaIdNotAndDeletedAtIsNull(phone, id)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Cafeteria phone already exists")
        }

        cafeteria.name = name
        cafeteria.phone = phone
        return cafeteriaRepository.save(cafeteria)
    }

    // حذف كافيتريا حذفاً ناعماً وتعطيل الموظفين المرتبطين بها وإبطال جلساتهم
    @Transactional
    fun deleteCafeteria(id: Int) {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }

        val now = LocalDateTime.now()
        val assignedEmployees = personRepository.findAllActiveByCafeteriaId(id)

        for (person in assignedEmployees) {
            val roleName = person.role?.roleName.orEmpty()
            if (!roleName.equals("ADMIN", ignoreCase = true)) {
                person.deletedAt = now
                personRepository.save(person)
                person.id?.let { personId ->
                    sessionRepository.deleteAll(sessionRepository.findAllByPerson_Id(personId))
                }
            }
        }

        cafeteria.deletedAt = now
        cafeteriaRepository.save(cafeteria)
    }

    // دالة داخلية تجلب الكافيتريا الفعالة وتمنع الموظف من الوصول لكافيتريا غير المسندة له
    private fun getCafeteriaEntityById(id: Int): Cafeteria {
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }

        if (
            currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true) &&
            id != currentUserProvider.requireCafeteriaId()
        ) {
            throw AccessDeniedException("You can only view your assigned cafeteria")
        }

        return cafeteria
    }
}