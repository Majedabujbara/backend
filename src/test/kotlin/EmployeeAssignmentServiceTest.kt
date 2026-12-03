import com.university.backend.assignment.port.CafeteriaRecord
import com.university.backend.assignment.port.EmployeeAssignmentStore
import com.university.backend.assignment.port.EmployeeRecord
import com.university.backend.assignment.service.EmployeeAssignmentService
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.exceptions.EmployeeNotFoundException
import com.university.backend.exceptions.InvalidEmployeeRoleException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class EmployeeAssignmentServiceTest {

    private lateinit var store: EmployeeAssignmentStore
    private lateinit var service: EmployeeAssignmentService

    @BeforeEach
    fun setUp() {
        store = mock(EmployeeAssignmentStore::class.java)
        service = EmployeeAssignmentService(store)
    }

    @Test
    fun `getAllEmployees returns mapped employee responses`() {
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

        val result = service.getAllEmployees()

        assertEquals(1, result.size)
        assertEquals(5L, result[0].id)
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
    }
}