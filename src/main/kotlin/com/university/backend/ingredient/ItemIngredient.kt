package com.university.backend.ingredient

import com.university.backend.item.Item
import jakarta.persistence.*
import java.io.Serializable
import java.math.BigDecimal

@Embeddable
data class ItemIngredientId(
    @Column(name = "item_id")
    val itemId: Int = 0,

    @Column(name = "ingredient_id")
    val ingredientId: Int = 0
) : Serializable

@Entity
@Table(
    name = "item_ingredients",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_item_ingredient",
            columnNames = ["item_id", "ingredient_id"]
        )
    ]
)
class ItemIngredient {

    @EmbeddedId
    var id: ItemIngredientId = ItemIngredientId()

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("itemId")
    @JoinColumn(
        name = "item_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_item_ingredients_item")
    )
    lateinit var item: Item

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("ingredientId")
    @JoinColumn(
        name = "ingredient_id",
        nullable = false,
        foreignKey = ForeignKey(name = "fk_item_ingredients_ingredient")
    )
    lateinit var ingredient: Ingredient

    @Column(name = "quantity_required", nullable = false, precision = 12, scale = 3)
    var quantityRequired: BigDecimal = BigDecimal.ZERO

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false, length = 16)
    var unit: IngredientUnit = IngredientUnit.G

    @Column(name = "removable", nullable = false)
    var removable: Boolean = false
}