package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.order.Order
import com.university.backend.person.Person
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

// Append-only: every column is updatable = false, so a saved movement never changes
@Entity
@Table(name = "ingredient_stock_updates")
class IngredientStockUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ingredient_stock_update_id")
    var id: Long? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "performed_by_user_id",
        nullable = false,
        updatable = false,
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_employee")
    )
    lateinit var employee: Person

    // Set only when an order took the ingredients
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "order_id",
        updatable = false,
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_order")
    )
    var order: Order? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "ingredient_id",
        nullable = false,
        updatable = false,
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_ingredient")
    )
    lateinit var ingredient: Ingredient

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "cafeteria_id",
        updatable = false,
        foreignKey = ForeignKey(name = "fk_ingredient_stock_updates_cafeteria")
    )
    var cafeteria: Cafeteria? = null

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 40, updatable = false)
    var movementType: IngredientMovementType = IngredientMovementType.CENTRAL_ADJUSTMENT

    @Column(name = "previous_quantity", nullable = false, precision = 14, scale = 3, updatable = false)
    var previousQuantity: BigDecimal = BigDecimal.ZERO

    @Column(name = "new_quantity", nullable = false, precision = 14, scale = 3, updatable = false)
    var newQuantity: BigDecimal = BigDecimal.ZERO

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false, length = 16, updatable = false)
    var unit: IngredientUnit = IngredientUnit.KG

    @Column(name = "updated_at", nullable = false, updatable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()

    // Amount that could not be restored into the cafeteria balance because it would
    // exceed the NUMERIC(14,3) ceiling; recorded explicitly so the audit shows the loss.
    @Column(name = "discarded_quantity", nullable = false, precision = 14, scale = 3, updatable = false)
    var discardedQuantity: BigDecimal = BigDecimal.ZERO
}