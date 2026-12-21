package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.order.Order
import com.university.backend.person.Person
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "ingredient_stock_updates")
class IngredientStockUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ingredient_stock_update_id")
    var id: Long? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "employee_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_employee")
    )
    lateinit var employee: Person

    // Set only when an order took the ingredients
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "order_id",
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_order")
    )
    var order: Order? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "ingredient_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_ingredient")
    )
    lateinit var ingredient: Ingredient

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "cafeteria_id",
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_cafeteria")
    )
    var cafeteria: Cafeteria? = null

    @Column(name = "movement_type", nullable = false, length = 40)
    var movementType: String = ""

    @Column(name = "previous_quantity", nullable = false, precision = 14, scale = 3)
    var previousQuantity: BigDecimal = BigDecimal.ZERO

    @Column(name = "new_quantity", nullable = false, precision = 14, scale = 3)
    var newQuantity: BigDecimal = BigDecimal.ZERO

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false, length = 16)
    var unit: IngredientUnit = IngredientUnit.KG

    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
}