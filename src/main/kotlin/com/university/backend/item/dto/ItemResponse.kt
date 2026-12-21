package com.university.backend.item.dto

import com.university.backend.item.Item
import java.math.BigDecimal

data class ItemResponse(
    val itemId: Int,
    val name: String,
    val price: BigDecimal,
    val active: Boolean,
    val imageUrl: String?,
    val description: String?
) {
    companion object {
        fun from(item: Item): ItemResponse {
            return ItemResponse(
                itemId = requireNotNull(item.itemId) {
                    "Saved item must have an ID"
                },
                name = item.name,
                price = item.price,
                active = item.active,
                imageUrl = item.imageUrl,
                description = item.description
            )
        }
    }
}