package com.university.backend.exception

class OrderAccessDeniedException(
    message: String = "You do not have permission to access this order receipt"
) : RuntimeException(message)