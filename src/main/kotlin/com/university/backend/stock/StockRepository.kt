package com.university.backend.stock

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface StockRepository : JpaRepository<Stock, Int> {

    fun findAllByCafeteriaCafeteriaIdAndActiveTrue(cafeteriaId: Int): List<Stock>

    fun findAllByCafeteriaCafeteriaIdAndActiveTrueAndVisibleOnMenuTrue(cafeteriaId: Int): List<Stock>

    fun existsByCafeteriaCafeteriaIdAndItemItemId(cafeteriaId: Int, itemId: Int): Boolean

    @Query("SELECT s.item.itemId FROM Stock s WHERE s.cafeteria.cafeteriaId = :cafeteriaId AND s.active = true")
    fun findItemIdsByCafeteriaId(@Param("cafeteriaId") cafeteriaId: Int): List<Int>

    // A visible stock row is what puts an item on a cafeteria's menu, including recipe-based items
    @Query("""
        SELECT s FROM Stock s JOIN FETCH s.item i
        WHERE s.cafeteria.cafeteriaId = :cafeteriaId
          AND i.itemId IN :itemIds AND i.active = true AND s.active = true
          AND s.visibleOnMenu = true
    """)
    fun findOfferedItems(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("itemIds") itemIds: Collection<Int>
    ): List<Stock>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s LEFT JOIN FETCH s.item WHERE s.stockId = :stockId")
    fun findByIdForUpdate(@Param("stockId") stockId: Int): Stock?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
    SELECT s FROM Stock s
    LEFT JOIN FETCH s.item
    WHERE s.cafeteria.cafeteriaId = :cafeteriaId
    AND s.item.itemId = :itemId
    """
    )
    fun findByCafeteriaAndItemForUpdate(
        @Param("cafeteriaId") cafeteriaId: Int,
        @Param("itemId") itemId: Int
    ): Stock?
}