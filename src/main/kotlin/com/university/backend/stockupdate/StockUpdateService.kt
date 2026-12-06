
package com.university.backend.stockupdate

import com.university.backend.person.PersonRepository
import com.university.backend.security.CurrentUserProvider
import com.university.backend.stock.Stock
import com.university.backend.stock.StockHistoryRecorder
import com.university.backend.stockupdate.dto.StockUpdateResponse
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class StockUpdateService(
    private val stockUpdateRepository: StockUpdateRepository,
    private val personRepository: PersonRepository,
    private val currentUserProvider: CurrentUserProvider
) : StockHistoryRecorder {

    @Transactional
    override fun recordStockChange(
        stock: Stock,
        employeeId: Long,
        previousQuantity: Int,
        newQuantity: Int
    ) {
        if (previousQuantity < 0 || newQuantity <= previousQuantity) {
            throw IllegalArgumentException(
                "New quantity must be greater than previous quantity"
            )
        }

        val employee = personRepository.findById(employeeId)
            .orElseThrow {
                IllegalStateException("Employee not found")
            }

        val stockUpdate = StockUpdate().apply {
            this.stock = stock
            this.employee = employee
            this.previousQuantity = previousQuantity
            this.newQuantity = newQuantity
        }

        stockUpdateRepository.save(stockUpdate)
    }

    @Transactional(readOnly = true)
    fun getStockHistory(): List<StockUpdateResponse> {

        if (currentUserProvider.role != "EMPLOYEE") {
            throw AccessDeniedException("Only employees can view stock history")
        }

        val cafeteriaId = currentUserProvider.requireCafeteriaId()

        return stockUpdateRepository
            .findAllByStock_Cafeteria_CafeteriaIdOrderByUpdatedAtDesc(cafeteriaId)
            .map { update ->
                StockUpdateResponse(
                    stockUpdateId = update.stockUpdateId!!,
                    stockId = update.stock!!.stockId!!,
                    itemId = update.stock!!.item!!.itemId!!,
                    itemName = update.stock!!.item!!.name,
                    employeeId = update.employee!!.id!!,
                    employeeName = update.employee!!.fullName,
                    previousQuantity = update.previousQuantity,
                    newQuantity = update.newQuantity,
                    addedQuantity = update.newQuantity - update.previousQuantity,
                    updatedAt = update.updatedAt
                )
            }
    }
}
