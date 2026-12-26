package com.university.backend.stock

import com.university.backend.item.dto.ItemResponse
import com.university.backend.stock.dtos.AddStockRequest
import com.university.backend.stock.dtos.ReplenishStockRequest
import com.university.backend.stock.dtos.SetMenuVisibilityRequest
import com.university.backend.stock.dtos.StockResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/inventory")
@PreAuthorize("hasRole('EMPLOYEE')")
class StockController(
    private val stockService: StockService
) {

    @GetMapping
    fun getMyInventory(): ResponseEntity<List<StockResponse>> {
        return ResponseEntity.ok(stockService.getMyCafeteriaStock())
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

    @PatchMapping("/{stockId}/visibility")
    fun setMenuVisibility(
        @PathVariable stockId: Int,
        @RequestBody request: SetMenuVisibilityRequest
    ): ResponseEntity<StockResponse> =
        ResponseEntity.ok(stockService.setMenuVisibility(stockId, request))
}