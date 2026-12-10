package com.university.backend.stockupdate

import org.springframework.data.jpa.repository.JpaRepository

interface StockUpdateRepository : JpaRepository<StockUpdate, Long> {

    fun findAllByStock_Cafeteria_CafeteriaIdOrderByUpdatedAtDesc(
        cafeteriaId: Int
    ): List<StockUpdate>
}