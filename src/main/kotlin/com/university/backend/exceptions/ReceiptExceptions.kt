package com.university.backend.exceptions

class ReceiptOrderNotFoundException(message: String) : RuntimeException(message)

class ReceiptOrderAccessDeniedException(message: String) : RuntimeException(message)

class ReceiptOrderNotCompletedException(message: String) : RuntimeException(message)