package com.university.backend.cafeteria

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.Optional

@Repository
interface CafeteriaRepository : JpaRepository<Cafeteria, Int> {

    fun findAllByDeletedAtIsNull(): List<Cafeteria>

    fun findByCafeteriaIdAndDeletedAtIsNull(cafeteriaId: Int): Optional<Cafeteria>

    // Used when deleting: waits for orders being created right now, and makes new ones wait
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cafeteria c WHERE c.cafeteriaId = :cafeteriaId AND c.deletedAt IS NULL")
    fun findActiveByIdForDelete(@Param("cafeteriaId") cafeteriaId: Int): Optional<Cafeteria>

    // Used when pausing/resuming: waits for orders being created right now,
    // and makes new ones wait (same WRITE lock semantics as delete)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cafeteria c WHERE c.cafeteriaId = :cafeteriaId AND c.deletedAt IS NULL")
    fun findActiveByIdForUpdate(@Param("cafeteriaId") cafeteriaId: Int): Optional<Cafeteria>

    // Used when ordering: orders don't block each other, only a delete does
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT c FROM Cafeteria c WHERE c.cafeteriaId = :cafeteriaId AND c.deletedAt IS NULL")
    fun findActiveByIdForOrder(@Param("cafeteriaId") cafeteriaId: Int): Optional<Cafeteria>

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
}