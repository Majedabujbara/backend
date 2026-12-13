package com.university.backend.payment

import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class ReceiptNumberGenerator {

    fun generate(year: Int = LocalDate.now().year, sequenceNumber: Long): String {
        val safeSequence = sequenceNumber.coerceAtLeast(1L)
        return String.format("RCP-%d-%05d", year, safeSequence)
    }
}