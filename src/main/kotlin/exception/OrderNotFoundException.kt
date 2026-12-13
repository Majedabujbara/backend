package com.university.backend.exception

class OrderNotFoundException(
    message: String = "Order not found"
) : RuntimeException(message)