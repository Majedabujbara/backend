<<<<<<< HEAD
package com.university.backend.employees

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.employees.dtos.AssignCafeteriaRequest
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.InvalidEmployeeRoleException
import com.university.backend.exceptions.UserNotFoundException
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.roles.Role
=======
import com.university.backend.assignment.port.CafeteriaRecord
import com.university.backend.assignment.port.EmployeeAssignmentStore
import com.university.backend.assignment.port.EmployeeRecord
import com.university.backend.assignment.service.EmployeeAssignmentService
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.EmployeeNotFoundException
import com.university.backend.exceptions.InvalidEmployeeRoleException
>>>>>>> main
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
<<<<<<< HEAD
import java.util.Optional

class EmployeeAssignmentServiceTest {

    private lateinit var personRepository: PersonRepository
    private lateinit var cafeteriaRepository: CafeteriaRepository
=======

class EmployeeAssignmentServiceTest {

    private lateinit var store: EmployeeAssignmentStore
>>>>>>> main
    private lateinit var service: EmployeeAssignmentService

    @BeforeEach
    fun setUp() {
<<<<<<< HEAD
        personRepository = mock(PersonRepository::class.java)
        cafeteriaRepository = mock(CafeteriaRepository::class.java)
        service = EmployeeAssignmentService(personRepository, cafeteriaRepository)
    }

    private fun createRole(name: String): Role {
        return Role().apply {
            roleName = name
        }
    }

    private fun createPerson(
        id: Long = 1L,
        fullName: String = "Omar Ahmad",
        email: String = "omar@university.edu",
        phone: String = "0790000000",
        role: Role? = createRole("EMPLOYEE"),
        cafeteria: Cafeteria? = null
    ): Person {
        return Person().apply {
            this.id = id
            this.fullName = fullName
            this.email = email
            this.phone = phone
            this.role = role
            this.cafeteria = cafeteria
        }
    }

    private fun createCafeteria(
        id: Int = 10,
        name: String = "Main Cafeteria",
        phone: String = "065000000"
    ): Cafeteria {
        return Cafeteria(
            cafeteriaId = id,
            name = name,
            phone = phone
        )
=======
        store = mock(EmployeeAssignmentStore::class.java)
        service = EmployeeAssignmentService(store)
>>>>>>> main
    }

    @Test
    fun `getAllEmployees returns mapped employee responses`() {
<<<<<<< HEAD
        val cafe = createCafeteria(id = 2, name = "Engineering Cafe")
        val emp = createPerson(
            id = 5L,
            fullName = "Sara Ali",
            email = "sara@university.edu",
            cafeteria = cafe
        )
        `when`(personRepository.findAllByRoleName("EMPLOYEE")).thenReturn(listOf(emp))
=======
        val emp = EmployeeRecord(
            id = 5L,
            name = "Sara Ali",
            email = "sara@university.edu",
            phone = "0790000000",
            role = "EMPLOYEE",
            cafeteriaId = 2
        )
        val cafe = CafeteriaRecord(
            cafeteriaId = 2,
            name = "Engineering Cafe",
            phone = "065000000"
        )

        `when`(store.findAllUsers()).thenReturn(listOf(emp))
        `when`(store.findCafeteriaById(2)).thenReturn(cafe)
>>>>>>> main

        val result = service.getAllEmployees()

        assertEquals(1, result.size)
        assertEquals(5L, result[0].id)
<<<<<<< HEAD
        assertEquals("Sara Ali", result[0].fullName)
        assertEquals(2, result[0].cafeteriaId)
        assertEquals("Engineering Cafe", result[0].cafeteriaName)
        verify(personRepository).findAllByRoleName("EMPLOYEE")
    }

    @Test
    fun `assignCafeteria assigns cafeteria when employee and cafeteria exist`() {
        val employee = createPerson(id = 1L, role = createRole("EMPLOYEE"))
        val cafeteria = createCafeteria(id = 3, name = "Library Cafe")

        `when`(personRepository.findById(1L)).thenReturn(Optional.of(employee))
        `when`(cafeteriaRepository.findById(3)).thenReturn(Optional.of(cafeteria))
        `when`(personRepository.save(employee)).thenReturn(employee)

        val response = service.assignCafeteria(1L, AssignCafeteriaRequest(cafeteriaId = 3))

        assertEquals(1L, response.id)
        assertEquals(3, response.cafeteriaId)
        assertEquals("Library Cafe", response.cafeteriaName)
        assertEquals(cafeteria, employee.cafeteria)
        verify(personRepository).save(employee)
    }

    @Test
    fun `assignCafeteria throws UserNotFoundException when employee does not exist`() {
        `when`(personRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows(UserNotFoundException::class.java) {
            service.assignCafeteria(99L, AssignCafeteriaRequest(cafeteriaId = 1))
        }

        verify(cafeteriaRepository, never()).findById(1)
    }

    @Test
    fun `assignCafeteria throws InvalidEmployeeRoleException when role is not EMPLOYEE`() {
        val customer = createPerson(id = 2L, role = createRole("CUSTOMER"))
        `when`(personRepository.findById(2L)).thenReturn(Optional.of(customer))

        assertThrows(InvalidEmployeeRoleException::class.java) {
            service.assignCafeteria(2L, AssignCafeteriaRequest(cafeteriaId = 1))
        }

        verify(cafeteriaRepository, never()).findById(1)
        verify(personRepository, never()).save(customer)
    }

    @Test
    fun `assignCafeteria throws CafeteriaNotFoundException when cafeteria does not exist`() {
        val employee = createPerson(id = 1L, role = createRole("EMPLOYEE"))
        `when`(personRepository.findById(1L)).thenReturn(Optional.of(employee))
        `when`(cafeteriaRepository.findById(404)).thenReturn(Optional.empty())

        assertThrows(CafeteriaNotFoundException::class.java) {
            service.assignCafeteria(1L, AssignCafeteriaRequest(cafeteriaId = 404))
        }

        verify(personRepository, never()).save(employee)
=======
        assertEquals("Sara Ali", result[0].name)
        assertEquals(2, result[0].cafeteriaId)
        assertEquals("Engineering Cafe", result[0].cafeteria?.name)
        verify(store).findAllUsers()
        verify(store).findCafeteriaById(2)
    }

    @Test
    fun `reassignEmployeeCafeteria updates cafeteria when employee and cafeteria exist`() {
        val employee = EmployeeRecord(
            id = 1L,
            name = "Omar Ahmad",
            email = "omar@university.edu",
            phone = "0790000000",
            role = "EMPLOYEE",
            cafeteriaId = 1
        )
        val targetCafeteria = CafeteriaRecord(
            cafeteriaId = 3,
            name = "Library Cafe",
            phone = "065111222"
        )
        val updatedEmployee = employee.copy(cafeteriaId = 3)

        `when`(store.findUserById(1L)).thenReturn(employee)
        `when`(store.findCafeteriaById(3)).thenReturn(targetCafeteria)
        `when`(store.updateEmployeeCafeteria(1L, 3)).thenReturn(updatedEmployee)

        val response = service.reassignEmployeeCafeteria(1L, 3)

        assertEquals(1L, response.id)
        assertEquals(3, response.cafeteriaId)
        assertEquals("Library Cafe", response.cafeteria?.name)
        verify(store).updateEmployeeCafeteria(1L, 3)
    }

    @Test
    fun `reassignEmployeeCafeteria throws EmployeeNotFoundException when employee does not exist`() {
        `when`(store.findUserById(99L)).thenReturn(null)

        assertThrows(EmployeeNotFoundException::class.java) {
            service.reassignEmployeeCafeteria(99L, 1)
        }

        verify(store, never()).findCafeteriaById(1)
        verify(store, never()).updateEmployeeCafeteria(99L, 1)
    }

    @Test
    fun `reassignEmployeeCafeteria throws InvalidEmployeeRoleException when role is not EMPLOYEE`() {
        val customer = EmployeeRecord(
            id = 2L,
            name = "Laila Sami",
            email = "laila@university.edu",
            phone = "0791234567",
            role = "CUSTOMER",
            cafeteriaId = null
        )
        `when`(store.findUserById(2L)).thenReturn(customer)

        assertThrows(InvalidEmployeeRoleException::class.java) {
            service.reassignEmployeeCafeteria(2L, 1)
        }

        verify(store, never()).findCafeteriaById(1)
        verify(store, never()).updateEmployeeCafeteria(2L, 1)
    }

    @Test
    fun `reassignEmployeeCafeteria throws CafeteriaNotFoundException when cafeteria does not exist`() {
        val employee = EmployeeRecord(
            id = 1L,
            name = "Omar Ahmad",
            email = "omar@university.edu",
            phone = "0790000000",
            role = "EMPLOYEE",
            cafeteriaId = 1
        )
        `when`(store.findUserById(1L)).thenReturn(employee)
        `when`(store.findCafeteriaById(404)).thenReturn(null)

        assertThrows(CafeteriaNotFoundException::class.java) {
            service.reassignEmployeeCafeteria(1L, 404)
        }

        verify(store, never()).updateEmployeeCafeteria(1L, 404)
>>>>>>> main
    }
}