package com.university.backend.order

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.cafeteria.CafeteriaRepository
import com.university.backend.order.dtos.EmployeeOrderItemResponse
import com.university.backend.payment.Payment
import com.university.backend.payment.PaymentMethod
import com.university.backend.payment.PaymentRepository
import com.university.backend.payment.Receipt
import com.university.backend.payment.ReceiptRepository
import com.university.backend.payment.dtos.ConfirmPaymentResponse
import com.university.backend.payment.dtos.PaymentResponse
import com.university.backend.payment.dtos.ReceiptItemResponse
import com.university.backend.payment.dtos.ReceiptResponse
import com.university.backend.order.dtos.EmployeeOrderResponse
import com.university.backend.person.Person
import com.university.backend.person.PersonRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.university.backend.ingredient.OrderItemRemovedIngredientRepository
import com.university.backend.order.dto.RemovedIngredientResponse

@Service
@Transactional(readOnly = true)
class EmployeeOrderService(
    private val orderRepository: OrderRepository,
    private val personRepository: PersonRepository,
    private val cafeteriaRepository: CafeteriaRepository,
    private val orderCancellationService: OrderCancellationService,
    private val receiptRepository: ReceiptRepository,
    private val paymentRepository: PaymentRepository,
    private val orderItemRemovedIngredientRepository: OrderItemRemovedIngredientRepository
) {

    @Transactional
    fun confirmPayment(orderId: Long): ConfirmPaymentResponse {
        val (employee, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val employeeCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val order = orderRepository.findByIdForUpdate(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        // edited: order.cafeteria is non-null (lateinit var on Order)
        if (order.cafeteria.cafeteriaId != employeeCafeteriaId) {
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
            OrderStatus.PENDING -> throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only ACCEPTED orders can have payment confirmed (current status: ${order.status})"
            )
            OrderStatus.ACCEPTED -> Unit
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
                subtotal = item.unitPrice.multiply(BigDecimal.valueOf(item.quantity.toLong())),
                removedIngredients = orderItemRemovedIngredientRepository
                    .findAllByOrderItem_Id(
                        item.id ?: throw IllegalStateException("Order item ID is missing")
                    )
                    .map { removedIngredient ->
                        RemovedIngredientResponse(
                            ingredientId = removedIngredient.ingredient?.id,
                            name = removedIngredient.ingredientName
                        )
                    }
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

    private fun buildReceiptNumber(orderId: Long, issuedAt: LocalDateTime): String =
        "RCP-" + issuedAt.format(DateTimeFormatter.ofPattern("yyyyMMdd")) +
                "-" + orderId.toString().padStart(6, '0')

    @Transactional
    fun cancelOrder(orderId: Long): EmployeeOrderResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val employeeCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val orderCafeteriaId = orderRepository.findCafeteriaIdByOrderId(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        if (orderCafeteriaId != employeeCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria order")
        }

        // Restores the stock of every item in the order. No stock history row is written:
        // history only records employees adding stock, not stock returned by a cancellation.
        val cancelledOrder = orderCancellationService.cancelOrder(orderId)

        return cancelledOrder.toEmployeeOrderResponse()
    }

    @Transactional
    fun acceptOrder(orderId: Long): EmployeeOrderResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val authenticatedCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val order = orderRepository.findByIdForUpdate(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        // edited: direct access to order.cafeteria.cafeteriaId
        val orderCafeteriaId = order.cafeteria.cafeteriaId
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

        val effectiveCafeteriaId = if (employeeCafeteriaId == 0) authenticatedCafeteriaId else employeeCafeteriaId
        if (effectiveCafeteriaId != authenticatedCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria orders")
        }

        // edited: pass Int directly instead of converting to Long
        return orderRepository.findEmployeeOrders(effectiveCafeteriaId, status)
            .map { it.toEmployeeOrderResponse() }
    }

    fun getEmployeeOrderDetails(
        orderId: Long,
        employeeCafeteriaId: Int
    ): EmployeeOrderResponse {
        val (_, cafeteria) = getAuthenticatedEmployeeAndCafeteria()
        val authenticatedCafeteriaId = cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Cafeteria not found")

        val effectiveCafeteriaId = if (employeeCafeteriaId == 0) authenticatedCafeteriaId else employeeCafeteriaId
        if (effectiveCafeteriaId != authenticatedCafeteriaId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this cafeteria orders")
        }

        val order = orderRepository.findDetailsById(orderId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: $orderId")

        // edited: direct access to order.cafeteria.cafeteriaId
        val orderCafeteriaId = order.cafeteria.cafeteriaId
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Order cafeteria is missing")

        if (orderCafeteriaId != effectiveCafeteriaId) {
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
        // edited: cafeteriaId is now Int without .toLong(), and order.cafeteria is non-null
        val cafeteriaId = this.cafeteria.cafeteriaId ?: 0
        val cafeteriaName = this.cafeteria.name

        val mappedItems = this.items.map { item ->
            val qty = item.quantity
            val subtotal = item.unitPrice.multiply(BigDecimal.valueOf(qty.toLong()))

            EmployeeOrderItemResponse(
                itemId = item.stock?.item?.itemId,
                itemName = item.itemName,
                quantity = qty,
                unitPrice = item.unitPrice,
                subtotal = subtotal,
                removedIngredients = orderItemRemovedIngredientRepository
                    .findAllByOrderItem_Id(
                        item.id ?: throw IllegalStateException("Order item ID is missing")
                    )
                    .map { removedIngredient ->
                        RemovedIngredientResponse(
                            ingredientId = removedIngredient.ingredient?.id,
                            name = removedIngredient.ingredientName
                        )
                    }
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