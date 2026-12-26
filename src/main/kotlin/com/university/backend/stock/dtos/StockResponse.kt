package com.university.backend.stock.dtos

import java.math.BigDecimal

data class StockResponse(
    val stockId: Int,
    val cafeteriaId: Int,
    val itemId: Int,
    val itemName: String,
    val itemPrice: BigDecimal,
    val itemActiveInCatalog: Boolean,
    val quantity: Int,
    val stockActive: Boolean,
    val visibleOnMenu: Boolean
)