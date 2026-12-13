package com.university.backend.exceptions

class ConflictException(
    val code: String,
    message: String
) : RuntimeException(message)