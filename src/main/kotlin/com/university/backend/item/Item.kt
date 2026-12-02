package com.university.backend.item

import jakarta.persistence.*
import java.math.BigDecimal

@Entity
@Table(name = "items")
class Item(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    var itemId: Int? = null,

    @Column(name = "name", nullable = false)
    var name: String = "",

    @Column(
        name = "price",
        nullable = false,
        precision = 10,
        scale = 2
    )
    var price: BigDecimal = BigDecimal.ZERO,

    @Column(name = "active", nullable = false)
    var active: Boolean = true
)