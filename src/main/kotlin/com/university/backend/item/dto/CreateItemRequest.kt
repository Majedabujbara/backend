package com.university.backend.item.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal

data class CreateItemRequest(
    // اسم الصنف: حد أدنى 2 وحد أقصى 120 حرفاً
    @field:NotBlank(message = "Item name cannot be empty")
    @field:Size(min = 2, max = 120, message = "Item name must be between 2 and 120 characters")
    val name: String,

    // السعر: موجب وبحد أقصى 999.99 (3 خانات صحيحة وخانتان عشريتان)
    @field:NotNull(message = "Item price is required")
    @field:DecimalMin(value = "0.01", inclusive = true, message = "Price must be at least 0.01")
    @field:DecimalMax(value = "999.99", inclusive = true, message = "Price must not exceed 999.99")
    @field:Digits(integer = 3, fraction = 2, message = "Price must have up to 3 integer digits and 2 decimal places")
    val price: BigDecimal,

    // Leave it out for a ready-made item
    @field:Valid
    val ingredients: List<RecipeIngredientRequest>? = null,

    @field:Size(max = 500, message = "Image URL must be at most 500 characters")
    val imageUrl: String? = null,

    @field:Size(max = 500, message = "Description must be at most 500 characters")
    val description: String? = null
)