package com.university.backend.ingredient

import com.university.backend.ingredient.dto.IngredientStockUpdateResponse
import com.university.backend.security.JwtAuthenticatedUser

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.person.Person
import com.university.backend.security.CurrentUserProvider
import com.university.backend.roles.Role
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.security.access.AccessDeniedException
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.transaction.annotation.EnableTransactionManagement
import org.springframework.transaction.IllegalTransactionStateException
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.AbstractPlatformTransactionManager
import org.springframework.transaction.support.DefaultTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.time.LocalDateTime


class IngredientStockHistoryModuleTest {

    private val repository = mock(IngredientStockUpdateRepository::class.java)
    private val movementService = mock(IngredientMovementService::class.java)
    private val recorder = IngredientStockHistoryRecorderService(repository, movementService)

    @Test
    fun `records valid ingredient movement with resolved relations`() {
        val ingredient = Ingredient().apply { id = 3; name = "Coffee beans" }
        val actor = Person().apply { id = 7L; fullName = "A. Employee"; role = Role(roleName = "EMPLOYEE") }
        val cafeteria = Cafeteria().apply { cafeteriaId = 11 }
        `when`(repository.findIngredient(3)).thenReturn(ingredient)
        `when`(repository.findActor(7L)).thenReturn(actor)
        `when`(repository.findCafeteria(11)).thenReturn(cafeteria)

        recorder.recordMovement(
            ingredientId = 3,
            movementType = IngredientStockMovementType.TRANSFER_IN,
            previousQuantity = BigDecimal("1.250"),
            newQuantity = BigDecimal("2.500"),
            unit = IngredientUnit.KG,
            actorId = 7L,
            cafeteriaId = 11
        )

        verify(movementService).record(
            IngredientMovementType.TRANSFER_IN, ingredient, cafeteria,
            BigDecimal("1.250"), BigDecimal("2.500"), 7L, null
        )
    }

    @Test
    fun `allows equal quantities for availability changes`() {
        val ingredient = Ingredient().apply { id = 3 }
        val actor = Person().apply { id = 7L; role = Role(roleName = "ADMIN") }
        `when`(repository.findIngredient(3)).thenReturn(ingredient)
        `when`(repository.findActor(7L)).thenReturn(actor)

        recorder.recordMovement(
            3, IngredientStockMovementType.SOFT_DELETE,
            BigDecimal("4.000"), BigDecimal("4.000"), IngredientUnit.KG, 7L
        )

        verify(movementService).record(
            IngredientMovementType.CENTRAL_ADJUSTMENT, ingredient, null,
            BigDecimal("4.000"), BigDecimal("4.000"), 7L, null
        )
    }

    @Test
    fun `rejects customer actors`() {
        `when`(repository.findIngredient(3)).thenReturn(Ingredient().apply { id = 3 })
        `when`(repository.findActor(7L)).thenReturn(
            Person().apply { id = 7L; role = Role(roleName = "CUSTOMER") }
        )

        assertThrows(AccessDeniedException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.ORDER_DEDUCTION,
                BigDecimal.ONE, BigDecimal.ZERO, IngredientUnit.KG, 7L, 11)
        }
        verifyNoInteractions(movementService)
    }

    @Test
    fun `rejects invalid identifiers quantities scale and movement before resolving entities`() {
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(0, IngredientStockMovementType.RESTORE, BigDecimal.ZERO, BigDecimal.ZERO, IngredientUnit.KG, 7L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal("0.0001"), BigDecimal.ZERO, IngredientUnit.KG, 7L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal("100000000000"), BigDecimal.ZERO, IngredientUnit.KG, 7L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal("-1"), BigDecimal.ZERO, IngredientUnit.KG, 7L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal.ZERO, BigDecimal.ZERO, IngredientUnit.KG, 0L)
        }
        verifyNoInteractions(repository)
    }

    @Test
    fun `rejects missing referenced ingredient`() {
        `when`(repository.findIngredient(3)).thenReturn(null)
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal.ZERO, BigDecimal.ZERO, IngredientUnit.KG, 7L)
        }
        verifyNoInteractions(movementService)
    }

    @Test
    fun `rejects missing actor and cafeteria references`() {
        val ingredient = Ingredient().apply { id = 3 }
        `when`(repository.findIngredient(3)).thenReturn(ingredient)
        `when`(repository.findActor(7L)).thenReturn(null)
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal.ZERO, BigDecimal.ZERO, IngredientUnit.KG, 7L)
        }

        val actor = Person().apply { id = 7L; role = Role(roleName = "ADMIN") }
        `when`(repository.findActor(7L)).thenReturn(actor)
        `when`(repository.findCafeteria(11)).thenReturn(null)
        assertThrows(IllegalArgumentException::class.java) {
            recorder.recordMovement(3, IngredientStockMovementType.RESTORE, BigDecimal.ZERO, BigDecimal.ZERO, IngredientUnit.KG, 7L, 11)
        }
        verifyNoInteractions(movementService)
    }

    @Test
    fun `employee history is restricted to assigned cafeteria`() {
        val currentUser = mock(CurrentUserProvider::class.java)
        `when`(currentUser.role).thenReturn("EMPLOYEE")
        `when`(currentUser.requireCafeteriaId()).thenReturn(11)
        `when`(repository.findHistory(null, null, null, 11, null, null, PageRequest.of(0, 20)))
            .thenReturn(PageImpl(emptyList()))
        val queryService = IngredientStockHistoryQueryService(repository, currentUser)

        assertEquals(0, queryService.getEmployeeHistory(11, 0, 20).totalElements)
        verify(repository).findHistory(null, null, null, 11, null, null, PageRequest.of(0, 20))
        assertThrows(AccessDeniedException::class.java) {
            queryService.getEmployeeHistory(12, 0, 20)
        }
    }

    @Test
    fun `admin filters and page arguments reach repository`() {
        val currentUser = mock(CurrentUserProvider::class.java)
        val repository = mock(IngredientStockUpdateRepository::class.java)
        `when`(repository.findHistory(
            3, IngredientMovementType.ORDER_DEDUCTION, 7L, 11, LocalDateTime.MIN, LocalDateTime.MAX,
            PageRequest.of(2, 10)
        )).thenReturn(PageImpl(emptyList()))
        val queryService = IngredientStockHistoryQueryService(repository, currentUser)

        queryService.getAdminHistory(
            3, "ORDER_DEDUCTION", 7L, 11, LocalDateTime.MIN, LocalDateTime.MAX, 2, 10
        )

        verify(repository).findHistory(
            3, IngredientMovementType.ORDER_DEDUCTION, 7L, 11, LocalDateTime.MIN, LocalDateTime.MAX,
            PageRequest.of(2, 10)
        )
    }

    @Test
    fun `history endpoints expose GET mappings`() {
        val admin = IngredientStockHistoryController::class.java
            .getMethod("getAdminHistory", Int::class.javaObjectType, String::class.java,
                Long::class.javaObjectType, Int::class.javaObjectType,
                LocalDateTime::class.java, LocalDateTime::class.java,
                Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
        val employee = IngredientStockHistoryController::class.java
            .getMethod("getEmployeeHistory", Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
        assertNotNull(admin.getAnnotation(org.springframework.web.bind.annotation.GetMapping::class.java))
        assertNotNull(employee.getAnnotation(org.springframework.web.bind.annotation.GetMapping::class.java))
    }

    @Test
    fun `MANDATORY recorder proxy rejects a call without a transaction`() {
        val context = AnnotationConfigApplicationContext(RecorderTransactionConfiguration::class.java)
        val proxy = context.getBean(IngredientStockHistoryRecorder::class.java)
        val repository = context.getBean(IngredientStockUpdateRepository::class.java)

        try {
            assertThrows(IllegalTransactionStateException::class.java) {
                proxy.recordMovement(3, IngredientStockMovementType.RESTORE,
                    BigDecimal.ZERO, BigDecimal.ZERO, IngredientUnit.KG, 7L)
            }
            verifyNoInteractions(repository)
        } finally {
            context.close()
        }
    }

    @Test
    fun `MANDATORY recorder proxy participates in an active caller transaction`() {
        val context = AnnotationConfigApplicationContext(RecorderTransactionConfiguration::class.java)
        val proxy = context.getBean(IngredientStockHistoryRecorder::class.java)
        val repository = context.getBean(IngredientStockUpdateRepository::class.java)
        val movementService = context.getBean(RecorderTransactionConfiguration::class.java).movementService
        val txManager = context.getBean(RecordingTransactionManager::class.java)

        try {
            val ingredient = stubValidActorAndIngredient(repository)
            TransactionTemplate(txManager).executeWithoutResult {
                proxy.recordMovement(3, IngredientStockMovementType.RESTORE,
                    BigDecimal.ZERO, BigDecimal.ONE, IngredientUnit.KG, 7L)
            }

            verify(movementService).record(
                IngredientMovementType.CENTRAL_ADJUSTMENT, ingredient, null,
                BigDecimal.ZERO, BigDecimal.ONE, 7L, null
            )
            assertTrue(txManager.lastTransaction!!.committed)
            assertTrue(proxy is org.springframework.aop.framework.Advised)
        } finally {
            context.close()
        }
    }

    @Test
    fun `recorder failure rolls back caller transaction through proxy`() {
        val context = AnnotationConfigApplicationContext(RecorderTransactionConfiguration::class.java)
        val proxy = context.getBean(IngredientStockHistoryRecorder::class.java)
        val repository = context.getBean(IngredientStockUpdateRepository::class.java)
        val movementService = context.getBean(RecorderTransactionConfiguration::class.java).movementService
        val txManager = context.getBean(RecordingTransactionManager::class.java)

        try {
            val ingredient = stubValidActorAndIngredient(repository)
            org.mockito.Mockito.doThrow(IllegalStateException("insert failed"))
                .`when`(movementService).record(
                    IngredientMovementType.CENTRAL_ADJUSTMENT, ingredient, null,
                    BigDecimal.ZERO, BigDecimal.ONE, 7L, null
                )

            assertThrows(IllegalStateException::class.java) {
                TransactionTemplate(txManager).executeWithoutResult {
                    proxy.recordMovement(3, IngredientStockMovementType.RESTORE,
                        BigDecimal.ZERO, BigDecimal.ONE, IngredientUnit.KG, 7L)
                }
            }

            assertTrue(txManager.lastTransaction!!.rolledBack)
        } finally {
            context.close()
        }
    }

    @Test
    fun `method security denies actual controller calls for wrong roles`() {
        val context = AnnotationConfigApplicationContext(HistoryMethodSecurityConfiguration::class.java)
        try {
            val controller = context.getBean(IngredientStockHistoryController::class.java)
            SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
                "customer", "", listOf(SimpleGrantedAuthority("ROLE_CUSTOMER"))
            )
            assertThrows(AccessDeniedException::class.java) {
                controller.getAdminHistory(null, null, null, null, null, null, 0, 20)
            }

            SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
                "admin", "", listOf(SimpleGrantedAuthority("ROLE_ADMIN"))
            )
            assertThrows(AccessDeniedException::class.java) {
                controller.getEmployeeHistory(11, 0, 20)
            }
        } finally {
            SecurityContextHolder.clearContext()
            context.close()
        }
    }

    private fun stubValidActorAndIngredient(repository: IngredientStockUpdateRepository): Ingredient {
        val ingredient = Ingredient().apply { id = 3 }
        `when`(repository.findIngredient(3)).thenReturn(ingredient)
        `when`(repository.findActor(7L)).thenReturn(
            Person().apply { id = 7L; role = Role(roleName = "EMPLOYEE") }
        )
        return ingredient
    }

    class RecordingTransactionManager : AbstractPlatformTransactionManager() {
        class TxState : org.springframework.transaction.support.SmartTransactionObject {
            var active = false
            var rollbackOnly = false
            var committed = false
            var rolledBack = false
            override fun isRollbackOnly(): Boolean = rollbackOnly
            override fun flush() = Unit
        }

        private val current = ThreadLocal<TxState>()
        var lastTransaction: TxState? = null
            private set

        override fun doGetTransaction(): Any = current.get() ?: TxState()
        override fun isExistingTransaction(transaction: Any): Boolean = (transaction as TxState).active
        override fun doBegin(transaction: Any, definition: TransactionDefinition) {
            val state = transaction as TxState
            state.active = true
            current.set(state)
            lastTransaction = state
        }
        override fun doCommit(status: DefaultTransactionStatus) {
            (status.transaction as TxState).committed = true
        }
        override fun doRollback(status: DefaultTransactionStatus) {
            (status.transaction as TxState).rolledBack = true
        }
        override fun doSetRollbackOnly(status: DefaultTransactionStatus) {
            (status.transaction as TxState).rollbackOnly = true
        }
        override fun doCleanupAfterCompletion(transaction: Any) {
            (transaction as TxState).active = false
            current.remove()
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    class RecorderTransactionConfiguration {
        @Bean
        fun ingredientStockUpdateRepository(): IngredientStockUpdateRepository =
            mock(IngredientStockUpdateRepository::class.java)

        @Bean
        fun recordingTransactionManager(): RecordingTransactionManager = RecordingTransactionManager()

        // Plain field, not a @Bean: a bean wrapping this mock would be AOP-proxied
        // for IngredientMovementService.record's MANDATORY transaction, breaking stubbing/verify.
        val movementService: IngredientMovementService = mock(IngredientMovementService::class.java)

        @Bean
        fun ingredientStockHistoryRecorder(
            repository: IngredientStockUpdateRepository
        ): IngredientStockHistoryRecorder = IngredientStockHistoryRecorderService(repository, movementService)
    }
}

@TestConfiguration(proxyBeanMethods = false)
@EnableMethodSecurity
class HistoryMethodSecurityConfiguration {
    @Bean
    fun ingredientStockHistoryQueryService(): IngredientStockHistoryQueryService =
        mock(IngredientStockHistoryQueryService::class.java)

    @Bean
    fun ingredientStockHistoryController(
        queryService: IngredientStockHistoryQueryService
    ) = IngredientStockHistoryController(queryService)
}

@SpringBootTest(properties = ["spring.flyway.enabled=false"])
class IngredientStockHistoryRepositoryIntegrationTest @Autowired constructor(
    private val jdbcTemplate: JdbcTemplate,
    private val recorder: IngredientStockHistoryRecorder,
    private val repository: IngredientStockUpdateRepository,
    private val queryService: IngredientStockHistoryQueryService
) {

    @Test
    @Transactional
    fun `persists and retrieves history fields through the existing table`() {
        val fixture = createFixture()
        recorder.recordMovement(
            fixture.ingredientId, IngredientStockMovementType.TRANSFER_IN,
            BigDecimal("1.250"), BigDecimal("2.500"), IngredientUnit.KG,
            fixture.adminId, fixture.cafeteriaId
        )

        val page = repository.findHistory(
            fixture.ingredientId, IngredientMovementType.TRANSFER_IN, fixture.adminId, fixture.cafeteriaId,
            null, null, PageRequest.of(0, 10)
        )
        val response = IngredientStockUpdateResponse.from(page.content.single())
        assertTrue(response.id > 0)
        assertEquals(fixture.ingredientId, response.ingredientId)
        assertEquals("Task04 ingredient ${fixture.suffix}", response.ingredientName)
        assertEquals("TRANSFER_IN", response.movementType)
        assertEquals(BigDecimal("1.250"), response.previousQuantity)
        assertEquals(BigDecimal("2.500"), response.newQuantity)
        assertEquals(IngredientUnit.KG, response.unit)
        assertEquals(fixture.adminId, response.actorId)
        assertEquals("Task04 Admin", response.actorName)
        assertEquals(fixture.cafeteriaId, response.cafeteriaId)
        assertNotNull(response.updatedAt)
    }

    @Test
    @Transactional
    fun `database query applies admin filters pagination and newest-first ordering`() {
        val fixture = createFixture()
        val events = listOf(
            IngredientStockMovementType.TRANSFER_IN,
            IngredientStockMovementType.ORDER_DEDUCTION,
            IngredientStockMovementType.ORDER_RESTORATION,
            IngredientStockMovementType.ORDER_DEDUCTION
        )
        events.forEachIndexed { index, movement ->
            recorder.recordMovement(
                fixture.ingredientId, movement,
                BigDecimal(index), BigDecimal(index + 1), IngredientUnit.KG,
                fixture.adminId, fixture.cafeteriaId
            )
        }

        val first = repository.findHistory(
            fixture.ingredientId, IngredientMovementType.ORDER_DEDUCTION, fixture.adminId, fixture.cafeteriaId,
            null, null, PageRequest.of(0, 1)
        )
        val second = repository.findHistory(
            fixture.ingredientId, IngredientMovementType.ORDER_DEDUCTION, fixture.adminId, fixture.cafeteriaId,
            null, null, PageRequest.of(1, 1)
        )

        assertEquals(2, first.totalElements)
        assertEquals(2, first.totalPages)
        assertEquals(1, first.numberOfElements)
        assertEquals(1, second.numberOfElements)
        assertTrue(first.content.single().id!! > second.content.single().id!!)

        val afterAllEvents = repository.findHistory(
            fixture.ingredientId, null, null, fixture.cafeteriaId,
            LocalDateTime.of(2999, 1, 1, 0, 0), null, PageRequest.of(0, 10)
        )
        val beforeAllEvents = repository.findHistory(
            fixture.ingredientId, null, null, fixture.cafeteriaId,
            null, LocalDateTime.of(2000, 1, 1, 0, 0), PageRequest.of(0, 10)
        )
        assertEquals(0, afterAllEvents.totalElements)
        assertEquals(0, beforeAllEvents.totalElements)
    }

    @Test
    @Transactional
    fun `employee history query returns only the authenticated assigned cafeteria`() {
        val fixture = createFixture(secondCafeteria = true)
        recorder.recordMovement(
            fixture.ingredientId, IngredientStockMovementType.TRANSFER_IN,
            BigDecimal.ZERO, BigDecimal.ONE, IngredientUnit.KG, fixture.adminId, fixture.cafeteriaId
        )
        recorder.recordMovement(
            fixture.ingredientId, IngredientStockMovementType.TRANSFER_IN,
            BigDecimal.ZERO, BigDecimal.ONE, IngredientUnit.KG, fixture.adminId, fixture.otherCafeteriaId
        )
        val employee = JwtAuthenticatedUser(
            fixture.employeeId, "task04-employee-${fixture.suffix}@example.test", "EMPLOYEE", fixture.cafeteriaId
        )
        SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
            employee, null, listOf(SimpleGrantedAuthority("ROLE_EMPLOYEE"))
        )

        try {
            val results = queryService.getEmployeeHistory(fixture.cafeteriaId, 0, 20)
            assertEquals(1, results.totalElements)
            assertEquals(fixture.cafeteriaId, results.content.single().cafeteriaId)
            assertThrows(AccessDeniedException::class.java) {
                queryService.getEmployeeHistory(fixture.otherCafeteriaId!!, 0, 20)
            }
        } finally {
            SecurityContextHolder.clearContext()
        }
    }

    private data class Fixture(
        val suffix: String,
        val cafeteriaId: Int,
        val otherCafeteriaId: Int?,
        val ingredientId: Int,
        val adminId: Long,
        val employeeId: Long
    )

    private fun createFixture(secondCafeteria: Boolean = false): Fixture {
        val suffix = java.util.UUID.randomUUID().toString()
        val cafeteriaId = jdbcTemplate.queryForObject(
            "INSERT INTO cafeterias (name, phone, created_at) VALUES (?, ?, CURRENT_TIMESTAMP) RETURNING cafeteria_id",
            Int::class.javaObjectType, "Task04 cafe $suffix", "7${suffix.replace("-", "").take(9)}"
        )!!
        val otherCafeteriaId = if (secondCafeteria) {
            jdbcTemplate.queryForObject(
                "INSERT INTO cafeterias (name, phone, created_at) VALUES (?, ?, CURRENT_TIMESTAMP) RETURNING cafeteria_id",
                Int::class.javaObjectType, "Task04 other cafe $suffix", "8${suffix.replace("-", "").take(9)}"
            )!!
        } else null
        val ingredientId = jdbcTemplate.queryForObject(
            "INSERT INTO ingredients (name, buy_price, base_unit, stock_quantity, active) VALUES (?, 1.00, 'KG', 0, true) RETURNING ingredient_id",
            Int::class.javaObjectType, "Task04 ingredient $suffix"
        )!!
        val adminRoleId = roleId("ADMIN")
        val employeeRoleId = roleId("EMPLOYEE")
        val adminId = insertPerson("Task04 Admin", "task04-admin-$suffix@example.test", adminRoleId, null, suffix)
        val employeeId = insertPerson("Task04 Employee", "task04-employee-$suffix@example.test", employeeRoleId, cafeteriaId, suffix)
        return Fixture(suffix, cafeteriaId, otherCafeteriaId, ingredientId, adminId, employeeId)
    }

    private fun roleId(name: String): Long = jdbcTemplate.queryForObject(
        "SELECT role_id FROM roles WHERE role_name = ?", Long::class.javaObjectType, name
    ) ?: error("Role $name not found")

    private fun insertPerson(name: String, email: String, roleId: Long, cafeteriaId: Int?, suffix: String): Long =
        jdbcTemplate.queryForObject(
            """INSERT INTO people (full_name, phone, email, hash_password, role_id, cafeteria_id)
               VALUES (?, ?, ?, 'test', ?, ?) RETURNING person_id""".trimIndent(),
            Long::class.javaObjectType, name,
            "9${(email.hashCode().toLong() and 0xffffffffL).toString().padStart(9, '0').takeLast(9)}",
            email, roleId, cafeteriaId
        )!!
}
