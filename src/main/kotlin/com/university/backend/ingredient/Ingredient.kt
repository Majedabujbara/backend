package com.university.backend.ingredient

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(
    name = "ingredients",
    uniqueConstraints = [UniqueConstraint(name = "uk_ingredients_name", columnNames = ["name"])]
)
class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ingredient_id")
    var id: Int? = null

    @Column(name = "name", nullable = false, length = 120)
    var name: String = ""

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    var unitPrice: BigDecimal = BigDecimal.ZERO

    @Enumerated(EnumType.STRING)
    @Column(name = "base_unit", nullable = false, length = 16)
    var baseUnit: IngredientUnit = IngredientUnit.KG

    @Column(name = "stock_quantity", nullable = false, precision = 14, scale = 3)
    var stockQuantity: BigDecimal = BigDecimal.ZERO

    @Column(name = "active", nullable = false)
    var active: Boolean = true

    @Column(name = "deleted_at")
    var deletedAt: LocalDateTime? = null
}