package com.university.backend.payment

import com.university.backend.order.Order
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "receipts")
class Receipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "receipt_id")
    var id: Long? = null

    @Column(name = "receipt_number", nullable = false, unique = true, length = 64)
    var receiptNumber: String = ""

    @Column(name = "cafeteria_name", nullable = false, length = 150)
    var cafeteriaName: String = ""

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    var totalAmount: BigDecimal = BigDecimal.ZERO

    @Column(name = "issued_at", nullable = false, updatable = false)
    var issuedAt: LocalDateTime = LocalDateTime.now()

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "order_id",
        nullable = false,
        unique = true,
        foreignKey = ForeignKey(name = "fk_receipts_order")
    )
    var order: Order? = null
}