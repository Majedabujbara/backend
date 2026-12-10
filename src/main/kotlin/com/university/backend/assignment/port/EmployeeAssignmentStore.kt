package com.university.backend.assignment.port

data class EmployeeRecord(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val cafeteriaId: Int?
)

data class CafeteriaRecord(
    val cafeteriaId: Int,
    val name: String,
    val phone: String
)

interface EmployeeAssignmentStore {
    fun findAllUsers(): List<EmployeeRecord>
    fun findUserById(userId: Long): EmployeeRecord?
    fun findCafeteriaById(cafeteriaId: Int): CafeteriaRecord?
    fun updateEmployeeCafeteria(employeeId: Long, newCafeteriaId: Int): EmployeeRecord
}