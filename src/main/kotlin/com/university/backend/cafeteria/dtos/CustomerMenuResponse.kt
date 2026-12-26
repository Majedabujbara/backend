package com.university.backend.cafeteria.dtos

import java.math.BigDecimal
import java.time.LocalDateTime

// Quantities are deliberately absent: customers only see whether something is available
data class CustomerMenuResponse(
    val cafeteriaId: Int,
    val cafeteriaName: String,
    val items: List<CustomerMenuItem>,
    val pausedAt: LocalDateTime? = null
)

data class CustomerMenuItem(
    val itemId: Int,
    val name: String,
    val price: BigDecimal,
    val available: Boolean,
    // Empty for ready-made items
    val ingredients: List<CustomerMenuIngredient>,
    // FAKE MERGE (test-branch): from PR #76 image/description
    val imageUrl: String? = null,
    val description: String? = null
)

data class CustomerMenuIngredient(
    val ingredientId: Int,
    val name: String,
    val removable: Boolean,
    // false on a removable ingredient: the item can still be ordered without it
    val available: Boolean
)
