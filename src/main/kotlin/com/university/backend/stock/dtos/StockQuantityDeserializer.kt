package com.university.backend.stock.dtos

import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.ValueDeserializer
import java.math.BigInteger

class StockQuantityDeserializer : ValueDeserializer<Int>() {
    override fun deserialize(parser: JsonParser, context: DeserializationContext): Int {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return context.reportInputMismatch(this, "Stock quantity must be a JSON integer")
        }
        // Reject out-of-Int-range values instead of silently truncating them (parser.intValue overflows).
        val value = parser.bigIntegerValue
        if (value < INT_MIN_BIG || value > INT_MAX_BIG) {
            return context.reportInputMismatch(this, "Stock quantity is out of range")
        }
        return value.toInt()
    }

    private companion object {
        val INT_MIN_BIG: BigInteger = BigInteger.valueOf(Int.MIN_VALUE.toLong())
        val INT_MAX_BIG: BigInteger = BigInteger.valueOf(Int.MAX_VALUE.toLong())
    }
}
