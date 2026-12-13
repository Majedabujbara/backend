package com.university.backend.payment

import com.university.backend.receipt.Receipt
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "payments")
class Payment(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    var paymentId: Long? = null,

    // Receipt -> Payment : One-to-One (بدون Cascade)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receipt_id", nullable = false, unique = true)
    var receipt: Receipt? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    var paymentMethod: PaymentMethod = PaymentMethod.CASH,

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    var amount: BigDecimal = BigDecimal.ZERO,

    @Column(name = "paid_at", nullable = false, updatable = false)
    var paidAt: LocalDateTime = LocalDateTime.now()
)