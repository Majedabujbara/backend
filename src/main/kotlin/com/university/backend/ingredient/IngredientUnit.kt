package com.university.backend.ingredient

import java.math.BigDecimal

enum class UnitCategory {
    MASS, VOLUME, COUNT
}

enum class IngredientUnit(
    val category: UnitCategory,
    val factorToBase: BigDecimal
) {
    KG(UnitCategory.MASS, BigDecimal("1000")),
    G(UnitCategory.MASS, BigDecimal.ONE),
    L(UnitCategory.VOLUME, BigDecimal("1000")),
    ML(UnitCategory.VOLUME, BigDecimal.ONE),
    PCS(UnitCategory.COUNT, BigDecimal.ONE);

    fun toSmallestUnit(amount: BigDecimal): BigDecimal =
        amount.multiply(factorToBase)

    fun convertTo(amount: BigDecimal, target: IngredientUnit): BigDecimal {
        require(this.category == target.category) {
            "Cannot convert between different unit categories: $this -> $target"
        }
        val inSmallest = this.toSmallestUnit(amount)
        return inSmallest.divide(target.factorToBase)
    }

    companion object {
        fun fromString(raw: String): IngredientUnit =
            valueOf(raw.trim().uppercase())

        fun parseBigDecimal(raw: String): BigDecimal {
            val cleaned = raw.trim()
            val value = BigDecimal(cleaned)
            require(value >= BigDecimal.ZERO) { "Quantity must not be negative" }
            return value
        }
    }
}