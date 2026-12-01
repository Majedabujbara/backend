package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.session.SessionRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

@Service
class CafeteriaService(
    private val cafeteriaRepository: CafeteriaRepository,
    private val currentUserProvider: CurrentUserProvider,
    private val personRepository: PersonRepository,
    private val sessionRepository: SessionRepository

) {

    @Transactional(readOnly = true)
    fun getAllCafeterias(): List<Cafeteria> {
        return if (currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true)) {
            listOf(getCafeteriaById(currentUserProvider.requireCafeteriaId()))
        } else {
            cafeteriaRepository.findAll()
        }
    }

    @Transactional(readOnly = true)
    fun getCafeteriaById(id: Int): Cafeteria {
        val cafeteria = cafeteriaRepository.findById(id).orElseThrow {
            CafeteriaNotFoundException("Cafeteria with ID $id not found")
        }

        if (
            currentUserProvider.role.equals("EMPLOYEE", ignoreCase = true) &&
            id != currentUserProvider.requireCafeteriaId()
        ) {
            throw AccessDeniedException("You can only view your assigned cafeteria")
        }

        return cafeteria
    }

    @Transactional
    fun createCafeteria(request: CreateCafeteriaRequest): Cafeteria {
        val name = request.name.trim()
        val phone = request.phone.trim()

        if (cafeteriaRepository.existsByNameIgnoreCase(name)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cafeteria name already exists"
            )
        }

        if (cafeteriaRepository.existsByPhone(phone)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cafeteria phone already exists"
            )
        }

        val cafeteria = Cafeteria(
            name = name,
            phone = phone
        )

        return cafeteriaRepository.save(cafeteria)
    }

    @Transactional
    fun updateCafeteria(id: Int, request: UpdateCafeteriaRequest): Cafeteria {
        val cafeteria = getCafeteriaById(id)

        val name = request.name.trim()
        val phone = request.phone.trim()

        if (cafeteriaRepository.existsByNameIgnoreCaseAndCafeteriaIdNot(name, id)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cafeteria name already exists"
            )
        }

        if (cafeteriaRepository.existsByPhoneAndCafeteriaIdNot(phone, id)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cafeteria phone already exists"
            )
        }

        cafeteria.name = name
        cafeteria.phone = phone

        return cafeteriaRepository.save(cafeteria)
    }

    @Transactional
    fun deleteCafeteria(id: Int) {
        val cafeteria = getCafeteriaById(id)
        try {

           var people = personRepository.findAllByCafeteria_CafeteriaId(cafeteriaId = id)

            for(person in people) {

                sessionRepository.deleteAll(sessionRepository.findAllByPerson_Id(person.id!!))

                person.deletedAt = LocalDateTime.now()

            }

            cafeteria.deletedAt = LocalDateTime.now()

        } catch (ex: DataIntegrityViolationException) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot delete cafeteria because employees are assigned to it"
            )
        }
    }
}