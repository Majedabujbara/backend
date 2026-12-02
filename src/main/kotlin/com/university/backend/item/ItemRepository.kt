package com.university.backend.item

import org.springframework.data.jpa.repository.JpaRepository

interface ItemRepository : JpaRepository<Item, Int> {

    fun findAllByActiveTrue(): List<Item>

    fun findByItemIdAndActiveTrue(itemId: Int): Item?
}