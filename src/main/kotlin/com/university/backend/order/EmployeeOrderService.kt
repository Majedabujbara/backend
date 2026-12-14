package com.university.backend.order

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.stock.Stock
import com.university.backend.stock.StockHistoryRecorder
import com.university.backend.stock.StockRepository
import org.springframework.security.core.context.SecurityContextHolder
import java.time.LocalDateTime
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

@Service
@Transactional(readOnly = true)
class EmployeeOrderService(
    private val orderRepository: OrderRepository,
    private val stockRepository: StockRepository,
    private val personRepository: PersonRepository,
    private val cafeteriaRepository: CafeteriaRepository,
    private val stockHistoryRecorder: StockHistoryRecorder
) {

    @Transactional
    fun cancelOrder(orderId: Long): EmployeeOrderResponse {
        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val employeeCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val order = orderRepository.findDetailsById(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        val orderCafeteriaId = order.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Order cafeteria is missing")

        if (orderCafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria order")
        }
        if (order.status != OrderStatus.PENDING) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only PENDING orders can be cancelled (current status: ${order.status})"
            )
        }
        order.status = OrderStatus.CANCELLED
        order.updatedAt = LocalDateTime.now()
        val savedOrder = orderRepository.saveAndFlush(order)
        val employeeId = employee.id
            ?: throw IllegalStateException("Employee ID cannot be null")

        for (orderItem in order.items) {
            val stockRef = orderItem.stock
                ?: throw IllegalStateException("OrderItem ${orderItem.id} has no associated Stock")
            val stockId = stockRef.stockId
                ?: throw IllegalStateException("Stock ID cannot be null")

            val lockedStock: Stock = stockRepository.findByIdForUpdate(stockId)
                ?: throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock record not found for item '${orderItem.itemName}'"
                )

            val previousQuantity = lockedStock.quantity
            val newQuantity = try {
                Math.addExact(previousQuantity, orderItem.quantity)
            } catch (_: ArithmeticException) {
                throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock quantity overflow")
            }

            lockedStock.quantity = newQuantity
            val savedStock = stockRepository.save(lockedStock)

            stockHistoryRecorder.recordStockChange(
                stock = savedStock,
                employeeId = employeeId,
                previousQuantity = previousQuantity,
                newQuantity = newQuantity
            )
        }

        return savedOrder.toEmployeeOrderResponse()
    }
    @Transactional
    fun acceptOrder(orderId: Long): EmployeeOrderResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val authenticatedCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")
        val order = orderRepository.findDetailsById(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")
        val orderCafeteriaId = order.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Order cafeteria is missing")
        if (orderCafeteriaId != authenticatedCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria order")
        }
        if (order.status != OrderStatus.PENDING) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only PENDING orders can be accepted (current status: ${order.status})"
            )
        }
        order.status = OrderStatus.ACCEPTED
        order.updatedAt = LocalDateTime.now()
        return orderRepository.save(order).toEmployeeOrderResponse()
    }
    fun getEmployeeOrders(
        employeeCafeteriaId: Int,
        status: OrderStatus?
    ): List<EmployeeOrderResponse> {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val authenticatedCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")
        if (employeeCafeteriaId != authenticatedCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria orders")
        }
        return orderRepository.findEmployeeOrders(employeeCafeteriaId.toLong(), status)
            .map { it.toEmployeeOrderResponse() }
    }

    fun getEmployeeOrderDetails(
        orderId: Long,
        employeeCafeteriaId: Int
    ): EmployeeOrderResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val authenticatedCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")
        if (employeeCafeteriaId != authenticatedCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria orders")
        }
        val order = orderRepository.findDetailsById(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        val orderCafeteriaId = order.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Order cafeteria is missing")

        if (orderCafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria order")
        }

        return order.toEmployeeOrderResponse()
    }

    private fun getAuthenticatedEmployeeAndCafeteria(): Pair<Person, Cafeteria> {
        val auth = SecurityContextHolder.getContext().authentication
        val email = auth?.name
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "User is not authenticated")

        val person = personRepository.findByEmailAndDeletedAtIsNull(email)
            .orElseThrow { ResponseStatusException(HttpStatus.UNAUTHORIZED, "Employee account not found") }

        if (person.deletedAt != null) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Employee account is inactive")
        }

        val roleName = person.role?.roleName?.uppercase()
        if (roleName != "EMPLOYEE") {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only employees can manage orders")
        }

        val assignedCafeteriaId = person.cafeteria?.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Employee is not assigned to any cafeteria")

        val activeCafeteria = cafeteriaRepository.findByCafeteriaIdAndDeletedAtIsNull(assignedCafeteriaId)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found or inactive") }

        return person to activeCafeteria
    }

    private fun Order.toEmployeeOrderResponse(): EmployeeOrderResponse {
        val cafeteriaId = (this.cafeteria?.cafeteriaId ?: 0).toLong()
        val cafeteriaName = this.cafeteria?.name ?: ""
        val mappedItems = this.items.map { item ->
            val qty = item.quantity
            val subtotal = item.unitPrice.multiply(BigDecimal.valueOf(qty.toLong()))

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