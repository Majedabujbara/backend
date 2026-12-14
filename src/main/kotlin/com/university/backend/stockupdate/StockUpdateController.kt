package com.university.backend.stockupdate

import com.university.backend.stockupdate.dto.StockUpdateResponse
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/employee/inventory/history")
@PreAuthorize("hasRole('EMPLOYEE')")
class StockUpdateController(
    private val stockUpdateService: StockUpdateService
) {

    @GetMapping
    fun getStockHistory(): ResponseEntity<List<StockUpdateResponse>> {
        return ResponseEntity.ok(stockUpdateService.getStockHistory())
    }
}