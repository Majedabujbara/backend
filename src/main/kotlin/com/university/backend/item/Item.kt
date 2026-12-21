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

    // اسم الصنف: حد أقصى 120 حرفاً مطابق لـ CreateItemRequest و UpdateItemRequest
    @Column(name = "name", nullable = false, length = 120)
    var name: String = "",

    // سعر الصنف: بحد أقصى 999.99 (3 خانات صحيحة وخانتان عشريتان)
    @Column(name = "price", nullable = false, precision = 5, scale = 2)
    var price: BigDecimal = BigDecimal.ZERO,

    @Column(name = "active", nullable = false)
    var active: Boolean = true,

    @Column(name = "image_url", length = 500)
    var imageUrl: String? = null,

    @Column(name = "description", length = 500)
    var description: String? = null
)