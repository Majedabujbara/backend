package com.university.backend.stock

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.item.Item
import jakarta.persistence.*

@Entity
@Table(
    name = "stock",
    uniqueConstraints = [
        UniqueConstraint(name = "uq_stock_cafeteria_item", columnNames = ["cafeteria_id", "item_id"])
    ]
)
 class Stock(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "stock_id")
     var stockId: Int? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "cafeteria_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_stock_cafeteria")
    )
     var cafeteria: Cafeteria? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "item_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_stock_item")
    )
     var item: Item? = null,

    @Column(name = "quantity", nullable = false)
     var quantity: Int = 0,

    @Column(name = "active", nullable = false)
     var active: Boolean = true,

    @Column(name = "visible_on_menu", nullable = false)
     var visibleOnMenu: Boolean = true
)