package com.university.backend.payment

import com.university.backend.person.Person
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "payments")
class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    var id: Long? = null

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    var paymentMethod: PaymentMethod = PaymentMethod.CASH

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    var amount: BigDecimal = BigDecimal.ZERO

    @Column(name = "paid_at", nullable = false, updatable = false)
    var paidAt: LocalDateTime = LocalDateTime.now()

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "receipt_id",
        nullable = false,
        unique = true,
        foreignKey = ForeignKey(name = "fk_payments_receipt")
    )
    var receipt: Receipt? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "confirmed_by_employee_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_payments_confirmed_by_employee")
    )
    var confirmedByEmployee: Person? = null
}