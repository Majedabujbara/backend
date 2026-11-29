package com.university.backend.cafeteria

import com.university.backend.exceptions.CafeteriaNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest

@Service
class CafeteriaService(
    private val cafeteriaRepository: CafeteriaRepository
) {

    @Transactional(readOnly = true)
    fun getAllCafeterias(): List<Cafeteria> {
        return cafeteriaRepository.findAll()
    }

    @Transactional(readOnly = true)
    fun getCafeteriaById(id: Int): Cafeteria {
        return cafeteriaRepository.findById(id)
            .orElseThrow {
                CafeteriaNotFoundException("Cafeteria with ID $id not found")
            }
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
    fun updateCafeteria(
        id: Int,
        request: UpdateCafeteriaRequest
    ): Cafeteria {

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