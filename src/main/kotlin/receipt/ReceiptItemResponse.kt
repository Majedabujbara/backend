package com.university.backend.receipt

import java.math.BigDecimal

data class ReceiptItemResponse(
    val itemName: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal
)