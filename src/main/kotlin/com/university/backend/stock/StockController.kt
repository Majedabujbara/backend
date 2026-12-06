package com.university.backend.stock

import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.StockResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import com.university.backend.stock.dtos.ReplenishStockRequest

@RestController
@RequestMapping("/api/cafeterias/{cafeteriaId}/stock")
class StockController(
    private val stockService: StockService
) {

    @GetMapping
    fun getCafeteriaStock(
        @PathVariable cafeteriaId: Int
    ): ResponseEntity<List<StockResponse>> {
        val stockList = stockService.getCafeteriaStock(cafeteriaId)
        return ResponseEntity.ok(stockList)
    }

    @PostMapping
    fun addItemToStock(
        @PathVariable cafeteriaId: Int,
        @Valid @RequestBody request: AddStockRequest
    ): ResponseEntity<StockResponse> {
        val createdStock = stockService.addItemToStock(cafeteriaId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(createdStock)
    }

    @PostMapping("/{stockId}/replenish")
    fun replenishStock(
        @PathVariable cafeteriaId: Int,
        @PathVariable stockId: Int,
        @Valid @RequestBody request: ReplenishStockRequest
    ): ResponseEntity<StockResponse> {
        val updatedStock = stockService.replenishStock(
            cafeteriaId,
            stockId,
            request
        )

        return ResponseEntity.ok(updatedStock)
    }
}