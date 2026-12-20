package com.university.backend.ingredient

import com.university.backend.order.OrderItem
import jakarta.persistence.*

@Entity
@Table(name = "order_item_removed_ingredients")
class OrderItemRemovedIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_removed_ingredient_id")
    var id: Long? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "order_item_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_order_item_removed_ingredients_order_item")
    )
    lateinit var orderItem: OrderItem

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "ingredient_id",
        foreignKey = ForeignKey(name = "fk_order_item_removed_ingredients_ingredient")
    )
    var ingredient: Ingredient? = null

    @Column(name = "ingredient_name", nullable = false, length = 120)
    var ingredientName: String = ""
}