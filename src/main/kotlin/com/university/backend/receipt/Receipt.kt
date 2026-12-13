package com.university.backend.receipt

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "receipts")
class Receipt(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "receipt_id")
    var receiptId: Long? = null,

    @Column(name = "receipt_number", nullable = false, unique = true, length = 50)
    var receiptNumber: String = "",

    // مؤقت: يتبدّل بعلاقة @OneToOne مع Order لما ينضاف
    @Column(name = "order_id", nullable = false, unique = true)
    var orderId: Long = 0,

    @Column(name = "cafeteria_name", nullable = false, length = 150)
    var cafeteriaName: String = "",

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    var totalAmount: BigDecimal = BigDecimal.ZERO,

    @Column(name = "issued_at", nullable = false, updatable = false)
    var issuedAt: LocalDateTime = LocalDateTime.now()
)