package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.person.Person
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.criteria.JoinType
import jakarta.persistence.criteria.Predicate
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

/**
 * Criteria implementation of [IngredientStockUpdateRepositoryCustom]. Predicates are
 * only added for non-null filters, so no untyped null parameters reach PostgreSQL
 * (which cannot infer their type) — same approach as IngredientMovementService.
 */
@Repository
class IngredientStockUpdateRepositoryImpl : IngredientStockUpdateRepositoryCustom {

    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun findHistory(
        ingredientId: Int?,
        movementType: IngredientMovementType?,
        actorId: Long?,
        cafeteriaId: Int?,
        from: LocalDateTime?,
        to: LocalDateTime?,
        pageable: Pageable
    ): Page<IngredientStockUpdate> {
        val builder = entityManager.criteriaBuilder
        val query = builder.createQuery(IngredientStockUpdate::class.java)
        val root = query.from(IngredientStockUpdate::class.java)
        root.fetch<Ingredient, Any>("ingredient")
        root.fetch<Person, Any>("employee")
        root.fetch<Cafeteria, Any>("cafeteria", JoinType.LEFT)

        val predicates = mutableListOf<Predicate>()
        ingredientId?.let { predicates += builder.equal(root.get<Ingredient>("ingredient").get<Int>("id"), it) }
        movementType?.let { predicates += builder.equal(root.get<IngredientMovementType>("movementType"), it) }
        actorId?.let { predicates += builder.equal(root.get<Person>("employee").get<Long>("id"), it) }
        cafeteriaId?.let { predicates += builder.equal(root.get<Cafeteria>("cafeteria").get<Int>("cafeteriaId"), it) }
        from?.let { predicates += builder.greaterThanOrEqualTo(root.get<LocalDateTime>("updatedAt"), it) }
        to?.let { predicates += builder.lessThanOrEqualTo(root.get<LocalDateTime>("updatedAt"), it) }

        query.select(root).where(*predicates.toTypedArray())
        query.orderBy(
            builder.desc(root.get<LocalDateTime>("updatedAt")),
            builder.desc(root.get<Long>("id"))
        )
        val rows = entityManager.createQuery(query)
            .setFirstResult(Math.toIntExact(pageable.offset))
            .setMaxResults(pageable.pageSize)
            .resultList

        val countQuery = builder.createQuery(Long::class.javaObjectType)
        val countRoot = countQuery.from(IngredientStockUpdate::class.java)
        val countPredicates = mutableListOf<Predicate>()
        ingredientId?.let { countPredicates += builder.equal(countRoot.get<Ingredient>("ingredient").get<Int>("id"), it) }
        movementType?.let { countPredicates += builder.equal(countRoot.get<IngredientMovementType>("movementType"), it) }
        actorId?.let { countPredicates += builder.equal(countRoot.get<Person>("employee").get<Long>("id"), it) }
        cafeteriaId?.let { countPredicates += builder.equal(countRoot.get<Cafeteria>("cafeteria").get<Int>("cafeteriaId"), it) }
        from?.let { countPredicates += builder.greaterThanOrEqualTo(countRoot.get<LocalDateTime>("updatedAt"), it) }
        to?.let { countPredicates += builder.lessThanOrEqualTo(countRoot.get<LocalDateTime>("updatedAt"), it) }
        countQuery.select(builder.count(countRoot)).where(*countPredicates.toTypedArray())
        val total = entityManager.createQuery(countQuery).singleResult

        return PageImpl(rows, pageable, total)
    }
}
