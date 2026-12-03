package com.university.backend.item

import org.springframework.data.jpa.repository.JpaRepository

interface ItemRepository : JpaRepository<Item, Int> {

    fun findAllByActiveTrueOrderByItemIdAsc(): List<Item>

    fun findByItemIdAndActiveTrue(itemId: Int): Item?

    fun existsByNameIgnoreCaseAndActiveTrue(name: String): Boolean

    fun existsByNameIgnoreCaseAndActiveTrueAndItemIdNot(
        name: String,
        itemId: Int
    ): Boolean
}