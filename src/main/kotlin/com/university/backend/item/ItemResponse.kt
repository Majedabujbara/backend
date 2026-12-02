package com.university.backend.item

import java.math.BigDecimal

data class ItemResponse(
    val itemId: Int,
    val name: String,
    val price: BigDecimal,
    val active: Boolean
)