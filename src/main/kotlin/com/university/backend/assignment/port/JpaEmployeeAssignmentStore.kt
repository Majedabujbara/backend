package com.university.backend.assignment.port

import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.UserNotFoundException
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class JpaEmployeeAssignmentStore(
    private val personRepository: PersonRepository,
    private val cafeteriaRepository: CafeteriaRepository
) : EmployeeAssignmentStore {

    @Transactional(readOnly = true)
    override fun findAllUsers(): List<EmployeeRecord> =
        personRepository.findAll().filter { it.deletedAt == null }.map { it.toRecord() }

    @Transactional(readOnly = true)
    override fun findUserById(userId: Long): EmployeeRecord? =
        personRepository.findByIdAndDeletedAtIsNull(userId).map { it.toRecord() }.orElse(null)

    @Transactional(readOnly = true)
    override fun findCafeteriaById(cafeteriaId: Int): CafeteriaRecord? =
        cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId)
            .map { CafeteriaRecord(requireNotNull(it.cafeteriaId), it.name, it.phone) }
            .orElse(null)

    @Transactional
    override fun updateEmployeeCafeteria(employeeId: Long, newCafeteriaId: Int): EmployeeRecord {
        val person = personRepository.findByIdAndDeletedAtIsNull(employeeId).orElseThrow {
            UserNotFoundException("Employee with id $employeeId not found")
        }
        val cafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(newCafeteriaId).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with id $newCafeteriaId not found")
        }
        person.cafeteria = cafeteria
        return personRepository.save(person).toRecord()
    }

    private fun Person.toRecord() = EmployeeRecord(
        id = requireNotNull(id),
        name = fullName,
        email = email,
        phone = phone,
        role = role?.roleName ?: "UNKNOWN",
        cafeteriaId = cafeteria?.cafeteriaId
    )
}