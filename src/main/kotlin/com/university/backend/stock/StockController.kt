package com.university.backend.stock

import com.university.backend.item.ItemResponse
import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.ReplenishStockRequest
import com.university.backend.stock.dtos.StockResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/employee/inventory")
class StockController(
    private val stockService: StockService
) {

    @GetMapping
    fun getMyCafeteriaStock(): ResponseEntity<List<StockResponse>> {
        val stockList = stockService.getMyCafeteriaStock()
        return ResponseEntity.ok(stockList)
    }

    @PostMapping
    fun addItemToMyStock(
        @Valid @RequestBody request: AddStockRequest
    ): ResponseEntity<StockResponse> {
        val createdStock = stockService.addItemToMyStock(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(createdStock)
    }

    @GetMapping("/available-items")
    fun getAvailableItems(): ResponseEntity<List<ItemResponse>> =
        ResponseEntity.ok(stockService.getAvailableItemsForMyCafeteria())

    @PostMapping("/{stockId}/replenish")
    fun replenishMyStock(
        @PathVariable stockId: Int,
        @Valid @RequestBody request: ReplenishStockRequest
    ): ResponseEntity<StockResponse> =
        ResponseEntity.ok(stockService.replenishMyStock(stockId, request))

}