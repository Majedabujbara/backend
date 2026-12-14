package com.university.backend.exceptions

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

class InsufficientStockException :
    ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Requested quantity is not available"
    )