package com.university.backend.ingredient

import com.university.backend.cafeteria.Cafeteria
import com.university.backend.person.Person
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.criteria.Predicate
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

/** Insert and read operations only; historical records have no update/delete API here. */
@Repository
class IngredientStockUpdateRepository {
    @field:PersistenceContext
    private lateinit var entityManager: EntityManager

    fun findIngredient(id: Int): Ingredient? = entityManager.find(Ingredient::class.java, id)

    fun findActor(id: Long): Person? = entityManager.find(Person::class.java, id)

    fun findCafeteria(id: Int): Cafeteria? = entityManager.find(Cafeteria::class.java, id)

    fun insert(update: IngredientStockUpdate) {
        entityManager.persist(update)
        entityManager.flush()
    }

    fun findHistory(
        ingredientId: Int?,
        movementType: String?,
        actorId: Long?,
        cafeteriaId: Int?,
        from: LocalDateTime?,
        to: LocalDateTime?,
        pageable: Pageable
    ): Page<IngredientStockUpdate> {
        val builder = entityManager.criteriaBuilder
        val query = builder.createQuery(IngredientStockUpdate::class.java)
        val root = query.from(IngredientStockUpdate::class.java)
        val predicates = mutableListOf<Predicate>()

        ingredientId?.let { predicates += builder.equal(root.get<Ingredient>("ingredient").get<Int>("id"), it) }
        movementType?.let { predicates += builder.equal(root.get<String>("movementType"), it) }
        actorId?.let { predicates += builder.equal(root.get<Person>("employee").get<Long>("id"), it) }
        cafeteriaId?.let { predicates += builder.equal(root.get<Cafeteria>("cafeteria").get<Int>("cafeteriaId"), it) }
        from?.let { predicates += builder.greaterThanOrEqualTo(root.get("updatedAt"), it) }
        to?.let { predicates += builder.lessThanOrEqualTo(root.get("updatedAt"), it) }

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
        movementType?.let { countPredicates += builder.equal(countRoot.get<String>("movementType"), it) }
        actorId?.let { countPredicates += builder.equal(countRoot.get<Person>("employee").get<Long>("id"), it) }
        cafeteriaId?.let { countPredicates += builder.equal(countRoot.get<Cafeteria>("cafeteria").get<Int>("cafeteriaId"), it) }
        from?.let { countPredicates += builder.greaterThanOrEqualTo(countRoot.get("updatedAt"), it) }
        to?.let { countPredicates += builder.lessThanOrEqualTo(countRoot.get("updatedAt"), it) }
        countQuery.select(builder.count(countRoot)).where(*countPredicates.toTypedArray())
        val total = entityManager.createQuery(countQuery).singleResult

        return PageImpl(rows, pageable, total)
    }
}
