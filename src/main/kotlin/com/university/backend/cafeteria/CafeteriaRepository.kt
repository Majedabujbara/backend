package com.university.backend.cafeteria

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.Optional

@Repository
interface CafeteriaRepository : JpaRepository<Cafeteria, Int> {

    fun findAllByDeletedAtIsNull(): List<Cafeteria>

    fun findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId: Int): Optional<Cafeteria>

    fun existsByNameIgnoreCaseAndDeletedAtIsNull(name: String): Boolean

    fun existsByNameIgnoreCaseAndCafeteriaIdNotAndDeletedAtIsNull(
        name: String,
        cafeteriaId: Int
    ): Boolean

    fun existsByPhoneAndDeletedAtIsNull(phone: String): Boolean

    fun existsByPhoneAndCafeteriaIdNotAndDeletedAtIsNull(
        phone: String,
        cafeteriaId: Int
    ): Boolean

    fun findByNameAndDeletedAtIsNull(name: String): Cafeteria?
}