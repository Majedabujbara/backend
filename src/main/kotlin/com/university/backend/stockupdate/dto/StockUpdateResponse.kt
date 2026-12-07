package com.university.backend.stockupdate.dto

import java.time.LocalDateTime

data class StockUpdateResponse(
    val stockUpdateId: Long,
    val stockId: Int,
    val itemId: Int,
    val itemName: String,
    val employeeId: Long,
    val employeeName: String,
    val previousQuantity: Int,
    val newQuantity: Int,
    val addedQuantity: Int,
    val updatedAt: LocalDateTime
)