package com.university.backend.order

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

@Service
@Transactional(readOnly = true)
class EmployeeOrderService(
    private val orderRepository: OrderRepository,
    private val personRepository: PersonRepository,
    private val cafeteriaRepository: CafeteriaRepository,
    private val orderCancellationService: OrderCancellationService
) {

    @Transactional
    fun cancelOrder(orderId: Long): EmployeeOrderResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()

        val employeeCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Cafeteria not found"
            )

        val orderCafeteriaId =
            orderRepository.findCafeteriaIdByOrderId(orderId)
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found with id: $orderId"
                )

        if (orderCafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied to this cafeteria order"
            )
        }

        val cancelledOrder =
            orderCancellationService.cancelOrder(orderId)

        return cancelledOrder.toEmployeeOrderResponse()
    }

    fun getEmployeeOrders(
        employeeCafeteriaId: Int,
        status: OrderStatus?
    ): List<EmployeeOrderResponse> {
        return orderRepository.findEmployeeOrders(employeeCafeteriaId.toLong(), status)
            .map { it.toEmployeeOrderResponse() }
    }

    fun getEmployeeOrderDetails(
        orderId: Long,
        employeeCafeteriaId: Int
    ): EmployeeOrderResponse {
        val order = orderRepository.findDetailsById(orderId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Order not found with id: $orderId"
            )

        val orderCafeteriaId = order.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Order cafeteria is missing"
            )

        if (orderCafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied to this cafeteria order"
            )
        }

        return order.toEmployeeOrderResponse()
    }

    private fun getAuthenticatedEmployeeAndCafeteria(): Pair<Person, Cafeteria> {
        val auth = SecurityContextHolder.getContext().authentication

        val email = auth?.name
            ?: throw ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "User is not authenticated"
            )

        val person = personRepository.findByEmailAndDeletedAtIsNull(email)
            .orElseThrow {
                ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Employee account not found"
                )
            }

        if (person.deletedAt != null) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Employee account is inactive"
            )
        }

        val roleName = person.role?.roleName?.uppercase()

        if (roleName != "EMPLOYEE") {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only employees can manage orders"
            )
        }

        val assignedCafeteriaId = person.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Employee is not assigned to any cafeteria"
            )

        val activeCafeteria =
            cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(assignedCafeteriaId)
                .orElseThrow {
                    ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cafeteria not found or inactive"
                    )
                }

        return person to activeCafeteria
    }

    private fun Order.toEmployeeOrderResponse(): EmployeeOrderResponse {
        val cafeteriaId = (this.cafeteria?.cafeteriaId ?: 0).toLong()
        val cafeteriaName = this.cafeteria?.name ?: ""

        val mappedItems = this.items.map { item ->
            val qty = item.quantity
            val subtotal = item.unitPrice.multiply(
                BigDecimal.valueOf(qty.toLong())
            )

            EmployeeOrderItemResponse(
                itemId = item.stock?.stockId?.toLong(),
                itemName = item.itemName,
                quantity = qty,
                unitPrice = item.unitPrice,
                subtotal = subtotal
            )
        }

        return EmployeeOrderResponse(
            orderId = this.id ?: 0L,
            cafeteriaId = cafeteriaId,
            cafeteriaName = cafeteriaName,
            status = this.status,
            totalAmount = this.totalPrice,
            createdAt = this.createdAt,
            items = mappedItems
        )
    }
}
