package com.university.backend.order

import com.university.backend.stock.Stock
import jakarta.persistence.*
import java.math.BigDecimal

@Entity
@Table(name = "order_items")
class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    var id: Long? = null

    @Column(name = "item_name", nullable = false, length = 120)
    var itemName: String = ""

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    var unitPrice: BigDecimal = BigDecimal.ZERO

    @Column(name = "quantity", nullable = false)
    var quantity: Int = 0

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "order_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_order_items_order")
    )
    var order: Order? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "stock_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_order_items_stock")
    )
    var stock: Stock? = null
}