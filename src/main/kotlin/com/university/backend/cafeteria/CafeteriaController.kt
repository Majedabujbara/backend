package com.university.backend.cafeteria

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.*
import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import jakarta.validation.Valid
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest

@RestController
@RequestMapping("/api/cafeterias")
class CafeteriaController(
    private val cafeteriaService: CafeteriaService
) {

    @GetMapping
    fun getAllCafeterias(): List<Cafeteria> {
        return cafeteriaService.getAllCafeterias()
    }

    @GetMapping("/{id}")
    fun getCafeteriaById(
        @PathVariable id: Int
    ): Cafeteria {
        return cafeteriaService.getCafeteriaById(id)
    }


    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createCafeteria(
        @Valid @RequestBody request: CreateCafeteriaRequest
    ): Cafeteria {
        return cafeteriaService.createCafeteria(request)
    }

    @PutMapping("/{id}")
    fun updateCafeteria(
        @PathVariable id: Int,
        @Valid @RequestBody request: UpdateCafeteriaRequest
    ): Cafeteria {
        return cafeteriaService.updateCafeteria(id, request)
    }

    @DeleteMapping("/{id}")
    fun deleteCafeteria(
        @PathVariable id: Int
    ) {
        cafeteriaService.deleteCafeteria(id)
    }
}