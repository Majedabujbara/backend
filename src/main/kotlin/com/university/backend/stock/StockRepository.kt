package com.university.backend.stock

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface StockRepository : JpaRepository<Stock, Int> {

    @EntityGraph(attributePaths = ["item"])
    fun findAllByCafeteria_CafeteriaIdAndActiveTrue(cafeteriaId: Int): List<Stock>

    fun existsByCafeteria_CafeteriaIdAndItem_ItemId(cafeteriaId: Int, itemId: Int): Boolean

    @Query("SELECT s.item.itemId FROM Stock s WHERE s.cafeteria.cafeteriaId = :cafeteriaId")
    fun findItemIdsByCafeteriaId(cafeteriaId: Int): List<Int>

    // SELECT ... FOR UPDATE: concurrent replenishments of the same stock wait for each other,
    // so no added quantity is lost and previous/new quantities stay accurate for the history.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s JOIN FETCH s.item WHERE s.stockId = :stockId")
    fun findByIdForUpdate(@Param("stockId") stockId: Int): Stock?
}