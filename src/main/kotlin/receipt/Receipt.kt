package com.university.backend.receipt

import com.university.backend.order.Order
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.ForeignKey
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "receipts")
class Receipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "receipt_id")
    var id: Long? = null

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "order_id",
        nullable = false,
        unique = true,
        foreignKey = ForeignKey(name = "fk_receipts_order")
    )
    var order: Order? = null

    @Column(name = "receipt_number", nullable = false, unique = true, length = 60)
    var receiptNumber: String = ""

    @Column(name = "issued_at", nullable = false, updatable = false)
    var issuedAt: LocalDateTime = LocalDateTime.now()
}