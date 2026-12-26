package com.university.backend.ingredient

enum class IngredientMovementType {
    CENTRAL_ADJUSTMENT, // admin adds to the central stock (cafeteria is null)
    TRANSFER_OUT,       // central stock goes down (cafeteria is null)
    TRANSFER_IN,        // cafeteria stock goes up
    ORDER_DEDUCTION,    // an order used the ingredient
    ORDER_CANCEL_RESTORE // a cancelled order gave the ingredients back
}
