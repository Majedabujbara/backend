package com.university.backend.item.dto

import java.math.BigDecimal

data class ItemRequest(
    val name: String? = null,
    val price: BigDecimal? = null
)