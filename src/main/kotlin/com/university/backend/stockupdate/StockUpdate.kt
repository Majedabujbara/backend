package com.university.backend.stockupdate

import com.university.backend.person.Person
import com.university.backend.stock.Stock
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "stock_updates")
class StockUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "stock_update_id")
    var stockUpdateId: Long? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "stock_id",
        nullable = false,
        updatable = false,
        foreignKey = ForeignKey(name = "fk_stock_updates_stock")
    )
    var stock: Stock? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "performed_by_user_id",
        nullable = false,
        updatable = false,
        foreignKey = ForeignKey(name = "fk_stock_updates_employee")
    )
    var employee: Person? = null

    @Column(name = "previous_quantity", nullable = false, updatable = false)
    var previousQuantity: Int = 0

    @Column(name = "new_quantity", nullable = false, updatable = false)
    var newQuantity: Int = 0

    @Column(name = "updated_at", nullable = false, updatable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()

    @PrePersist
    fun setTimestamp() {
        updatedAt = LocalDateTime.now()
    }
}