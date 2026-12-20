package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(
    name = "cafeteria_ingredients",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_cafeteria_ingredient",
            columnNames = ["cafeteria_id", "ingredient_id"]
        )
    ]
)
class CafeteriaIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cafeteria_ingredient_id")
    var id: Int? = null

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "cafeteria_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_cafeteria_ingredients_cafeteria")
    )
    lateinit var cafeteria: Cafeteria

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "ingredient_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_cafeteria_ingredients_ingredient")
    )
    lateinit var ingredient: Ingredient

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    var quantity: BigDecimal = BigDecimal.ZERO

    @Column(name = "active", nullable = false)
    var active: Boolean = true

    @Column(name = "deleted_at")
    var deletedAt: LocalDateTime? = null
}