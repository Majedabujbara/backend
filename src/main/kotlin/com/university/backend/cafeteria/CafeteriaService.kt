package com.university.backend.cafeteria

import com.university.backend.exceptions.CafeteriaNotFoundException
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import com.university.backend.security.CurrentUserProvider
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CafeteriaService(
    private val cafeteriaRepository: CafeteriaRepository,
    private val currentUserProvider: CurrentUserProvider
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
        val cafeteria = Cafeteria(
            name = request.name.trim(),
            phone = request.phone.trim()
        )
        return cafeteriaRepository.save(cafeteria)
    }

    @Transactional
    fun updateCafeteria(id: Int, request: UpdateCafeteriaRequest): Cafeteria {
        val cafeteria = getCafeteriaById(id)
        cafeteria.name = request.name.trim()
        cafeteria.phone = request.phone.trim()
        return cafeteriaRepository.save(cafeteria)
    }

    @Transactional
    fun deleteCafeteria(id: Int) {
        val cafeteria = getCafeteriaById(id)
        cafeteriaRepository.delete(cafeteria)
    }
}