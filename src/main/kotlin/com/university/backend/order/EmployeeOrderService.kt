package com.university.backend.order

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.payment.Payment
import com.university.backend.payment.PaymentMethod
import com.university.backend.payment.PaymentRepository
import com.university.backend.payment.Receipt
import com.university.backend.payment.ReceiptRepository
import com.university.backend.payment.dtos.ConfirmPaymentResponse
import com.university.backend.payment.dtos.PaymentResponse
import com.university.backend.payment.dtos.ReceiptItemResponse
import com.university.backend.payment.dtos.ReceiptResponse
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import com.university.backend.stock.Stock
import com.university.backend.stock.StockHistoryRecorder
import com.university.backend.stock.StockRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.core.context.SecurityContextHolder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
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
    private val stockHistoryRecorder: StockHistoryRecorder,
    private val receiptRepository: ReceiptRepository,
    private val paymentRepository: PaymentRepository
) {


    @Transactional
    fun confirmPayment(orderId: Long): ConfirmPaymentResponse {


        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()


        val employeeCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val order = orderRepository.findByIdForUpdate(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        if (order.cafeteria?.cafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria order")
        }

        when (order.status) {
            OrderStatus.COMPLETED -> throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Payment for this order has already been confirmed"
            )
            OrderStatus.CANCELLED -> throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cancelled orders cannot be paid"
            )
            OrderStatus.PENDING, OrderStatus.ACCEPTED -> Unit
        }

        val orderIdValue = order.id
            ?: throw IllegalStateException("Order ID cannot be null")
        if (receiptRepository.existsByOrder_Id(orderIdValue)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "A receipt has already been issued for this order")
        }

        val now = LocalDateTime.now()

        val receiptItems = order.items.map { item ->
            ReceiptItemResponse(
                itemName = item.itemName,
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                subtotal = item.unitPrice.multiply(BigDecimal.valueOf(item.quantity.toLong()))
            )
        }

        val receipt = try {
            receiptRepository.saveAndFlush(Receipt().apply {
                this.order = order
                this.receiptNumber = buildReceiptNumber(orderIdValue, now)
                this.cafeteriaName = cafeteria.name
                this.totalAmount = order.totalPrice
                this.issuedAt = now
            })
        } catch (_: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "A receipt has already been issued for this order")
        }

        val payment = try {
            paymentRepository.saveAndFlush(Payment().apply {
                this.receipt = receipt
                this.paymentMethod = PaymentMethod.CASH
                this.amount = order.totalPrice
                this.paidAt = now
                this.confirmedByEmployee = employee
            })
        } catch (_: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Payment for this receipt has already been recorded")
        }

        order.status = OrderStatus.COMPLETED
        order.updatedAt = now
        orderRepository.save(order)

        return ConfirmPaymentResponse(
            orderId = orderIdValue,
            orderStatus = order.status,
            receipt = ReceiptResponse(
                receiptId = receipt.id ?: 0L,
                receiptNumber = receipt.receiptNumber,
                orderId = orderIdValue,
                cafeteriaName = receipt.cafeteriaName,
                totalAmount = receipt.totalAmount,
                issuedAt = receipt.issuedAt,
                items = receiptItems
            ),
            payment = PaymentResponse(
                paymentId = payment.id ?: 0L,
                paymentMethod = payment.paymentMethod,
                amount = payment.amount,
                paidAt = payment.paidAt,
                confirmedByEmployeeId = employee.id ?: 0L,
                confirmedByEmployeeName = employee.fullName
            )
        )
    }

    /** e.g. RCP-20261213-000042: issue date + zero-padded order id (one receipt per order). */
    private fun buildReceiptNumber(orderId: Long, issuedAt: LocalDateTime): String =
        "RCP-" + issuedAt.format(DateTimeFormatter.ofPattern("yyyyMMdd")) +
            "-" + orderId.toString().padStart(6, '0')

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