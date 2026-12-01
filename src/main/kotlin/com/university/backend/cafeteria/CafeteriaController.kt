package com.university.backend.cafeteria

import com.university.backend.cafeteria.dtos.CreateCafeteriaRequest
import com.university.backend.cafeteria.dtos.UpdateCafeteriaRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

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
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteCafeteria(
        @PathVariable id: Int
    ) {
        cafeteriaService.deleteCafeteria(id)
    }
}