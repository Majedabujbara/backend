package com.university.backend.ingredient

enum class IngredientMovementType {
    CENTRAL_ADJUSTMENT, // admin sets the central stock (cafeteria is null)
    TRANSFER_OUT,       // central stock goes down (cafeteria is null)
    TRANSFER_IN,        // cafeteria stock goes up
    ORDER_DEDUCTION     // an order used the ingredient
}
