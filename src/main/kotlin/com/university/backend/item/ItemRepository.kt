package com.university.backend.item

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ItemRepository : JpaRepository<Item, Int> {

    fun findAllByActiveTrueOrderByItemIdAsc(): List<Item>

    fun findByItemIdAndActiveTrue(itemId: Int): Item?

    // Two admins editing the same item or recipe wait for each other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.itemId = :itemId AND i.active = true")
    fun findActiveByIdForUpdate(@Param("itemId") itemId: Int): Item?

    fun existsByNameIgnoreCaseAndActiveTrue(name: String): Boolean

    fun existsByNameIgnoreCaseAndActiveTrueAndItemIdNot(
        name: String,
        itemId: Int
    ): Boolean
}