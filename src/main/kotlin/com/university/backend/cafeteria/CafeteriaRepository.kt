package com.university.backend.cafeteria

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CafeteriaRepository : JpaRepository<Cafeteria, Int> {

    fun existsByNameIgnoreCase(name: String): Boolean

    fun existsByNameIgnoreCaseAndCafeteriaIdNot(
        name: String,
        cafeteriaId: Int
    ): Boolean

    fun existsByPhone(phone: String): Boolean

    fun existsByPhoneAndCafeteriaIdNot(
        phone: String,
        cafeteriaId: Int
    ): Boolean
}
    fun findByName(name: String): Cafeteria?
}
