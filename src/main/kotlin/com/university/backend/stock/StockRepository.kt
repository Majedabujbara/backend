package com.university.backend.stock

import org.springframework.data.jpa.repository.JpaRepository

interface StockRepository : JpaRepository<Stock, Int> {
    fun findAllByCafeteria_CafeteriaIdAndActiveTrue(cafeteriaId: Int): List<Stock>
    fun existsByCafeteria_CafeteriaIdAndItem_ItemId(cafeteriaId: Int, itemId: Int): Boolean
}