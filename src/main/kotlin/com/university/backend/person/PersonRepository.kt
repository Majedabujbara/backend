package com.university.backend.person

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.Optional

@Repository
interface PersonRepository : JpaRepository<Person, Long> {

    @EntityGraph(attributePaths = ["role", "cafeteria"])
    fun findByEmail(email: String): Optional<Person>

    @EntityGraph(attributePaths = ["role", "cafeteria"])
    fun findByEmailAndDeletedAtIsNull(email: String): Optional<Person>

    fun existsByEmailIgnoreCaseAndDeletedAtIsNull(email: String): Boolean

    fun existsByEmailIgnoreCaseAndIdNotAndDeletedAtIsNull(email: String, id: Long): Boolean

    @EntityGraph(attributePaths = ["role", "cafeteria"])
    fun findByIdAndDeletedAtIsNull(id: Long): Optional<Person>

    // Shared lock when the customer creates an order: waits for a concurrent
    // admin delete (WRITE lock below) and blocks it until the order commits.
    @Lock(LockModeType.PESSIMISTIC_READ)
    @EntityGraph(attributePaths = ["role", "cafeteria"])
    @Query("SELECT p FROM Person p WHERE p.id = :id AND p.deletedAt IS NULL")
    fun findByIdAndDeletedAtIsNullForShare(@Param("id") id: Long): Optional<Person>

    // Exclusive lock when an admin deletes the account: waits for in-flight
    // order creation by this customer, and makes new ones wait.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = ["role", "cafeteria"])
    @Query("SELECT p FROM Person p WHERE p.id = :id AND p.deletedAt IS NULL")
    fun findByIdAndDeletedAtIsNullForUpdate(@Param("id") id: Long): Optional<Person>

    @EntityGraph(attributePaths = ["role", "cafeteria"])
    @Query("SELECT p FROM Person p WHERE LOWER(p.role.roleName) = LOWER(:roleName) AND p.deletedAt IS NULL")
    fun findAllActiveByRoleName(@Param("roleName") roleName: String): List<Person>

    @EntityGraph(attributePaths = ["role", "cafeteria"])
    @Query("SELECT p FROM Person p WHERE p.cafeteria.cafeteriaId = :cafeteriaId AND p.deletedAt IS NULL")
    fun findAllActiveByCafeteriaId(@Param("cafeteriaId") cafeteriaId: Int): List<Person>
}