package com.university.backend.person

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.roles.Role
import jakarta.persistence.*
import org.hibernate.annotations.SQLRestriction
import java.time.LocalDateTime

@Entity
@Table(name = "people")                 // no uniqueConstraints
@SQLRestriction("deleted_at IS NULL")   // every JPA query sees active people only
class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "person_id")
    var id: Long? = null

    @Column(name = "full_name", nullable = false, length = 75)
    var fullName: String = ""

    @Column(name = "phone", nullable = false, length = 20)
    var phone: String = ""

    @Column(name = "email", nullable = false, length = 150)   // no unique = true
    var email: String = ""

    @Column(name = "hash_password", nullable = false)
    var hashPassword: String = ""

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false, foreignKey = ForeignKey(name = "fk_people_role"))
    var role: Role? = null

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cafeteria_id", foreignKey = ForeignKey(name = "fk_people_cafeteria"))
    var cafeteria: Cafeteria? = null

    // null = active, a date = soft-deleted at that time
    @Column(name = "deleted_at")
    var deletedAt: LocalDateTime? = null
}