package com.university.backend.cafeteria

import jakarta.persistence.*
import org.hibernate.annotations.SQLRestriction
import java.time.LocalDateTime

@Entity
@Table(name = "cafeterias")
@SQLRestriction("deleted_at IS NULL")   // every JPA query sees active cafeterias only
class Cafeteria(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cafeteria_id")
    var cafeteriaId: Int? = null,

    @Column(name = "name", nullable = false, length = 100)    // no unique = true
    var name: String = "",

    @Column(name = "phone", nullable = false, length = 20)    // no unique = true
    var phone: String = "",

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "deleted_at")
    var deletedAt: LocalDateTime? = null
)