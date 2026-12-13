package com.university.backend.exception

class OrderNotCompletedException(
    message: String = "Receipt can only be generated for completed orders"
) : RuntimeException(message)