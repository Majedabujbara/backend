package com.university.backend.stock

import org.springframework.data.jpa.repository.JpaRepository
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional

interface StockRepository : JpaRepository<Stock, Int> {
    fun findAllByCafeteria_CafeteriaIdAndActiveTrue(cafeteriaId: Int): List<Stock>
    fun existsByCafeteria_CafeteriaIdAndItem_ItemId(cafeteriaId: Int, itemId: Int): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.stockId = :stockId")
    fun findByIdForUpdate(
        @Param("stockId") stockId: Int
    ): Optional<Stock>
}