package com.university.backend.exceptions

import com.university.backend.item.exceptions.ItemNotFoundException
import io.jsonwebtoken.JwtException
import jakarta.validation.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ResponseStatusException
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.dao.OptimisticLockingFailureException
import jakarta.persistence.PessimisticLockException
import jakarta.persistence.OptimisticLockException
import jakarta.persistence.LockTimeoutException

data class ApiErrorResponse(
    val message: String,
    val errors: Map<String, String>? = null,
    val code: String = "REQUEST_FAILED"
)
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyExistsException::class)
    fun handleDuplicateEmail(
        exception: EmailAlreadyExistsException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Email already exists"
        )
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationException(
        exception: MethodArgumentNotValidException
    ): ResponseEntity<ApiErrorResponse> {
        val errors = exception.bindingResult.fieldErrors.associate {
            it.field to (it.defaultMessage ?: "Invalid value")
        }
        val response = ApiErrorResponse(
            message = "Validation failed",
            errors = errors
        )
        return ResponseEntity
            .badRequest()
            .body(response)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleInvalidJson(
        exception: HttpMessageNotReadableException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = "Invalid or malformed request body"
        )
        return ResponseEntity.badRequest()
            .body(response)
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDatabaseConstraintViolation(
        exception: DataIntegrityViolationException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = "The request conflicts with existing database data"
        )
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response)
    }

    @ExceptionHandler(value = [InvalidCredentialsException::class])
    open fun handleInvalidCredentials(
        exception: InvalidCredentialsException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Invalid email or password"
        )
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(response)
    }

    @ExceptionHandler(UserNotFoundException::class)
    fun handleUserNotFound(
        exception: UserNotFoundException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "User not found"
        )
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(response)
    }

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNoSuchElement(
        exception: NoSuchElementException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Resource not found"
        )
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(response)
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgument(
        exception: IllegalArgumentException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Invalid request"
        )
        return ResponseEntity
            .badRequest()
            .body(response)
    }

    @ExceptionHandler(JwtException::class)
    fun handleJwtException(
        exception: JwtException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = "Invalid or expired token"
        )
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(response)
    }

    @ExceptionHandler(
        value = [
            EmployeeNotFoundException::class,
            CafeteriaNotFoundException::class,
            ItemNotFoundException::class,
        ]
    )
    fun handleNotFound(
        exception: RuntimeException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Resource not found"
        )
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(response)
    }

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatusException(
        exception: ResponseStatusException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.reason ?: "Request failed"
        )
        return ResponseEntity
            .status(exception.statusCode)
            .body(response)
    }

    @ExceptionHandler(InvalidEmployeeRoleException::class)
    fun handleInvalidEmployeeRole(
        exception: InvalidEmployeeRoleException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Invalid employee role"
        )
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(response)
    }

    @ExceptionHandler(InvalidEmployeeAssignmentException::class)
    fun handleInvalidEmployeeAssignment(
        exception: InvalidEmployeeAssignmentException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Invalid employee assignment"
        )
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(response)
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(
        exception: ConstraintViolationException
    ): ResponseEntity<ApiErrorResponse> {
        val errors = exception.constraintViolations.associate {
            it.propertyPath.toString() to it.message
        }
        val response = ApiErrorResponse(
            message = "Validation failed",
            errors = errors
        )
        return ResponseEntity
            .badRequest()
            .body(response)
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(
        exception: AccessDeniedException
    ): ResponseEntity<ApiErrorResponse> {
        val response = ApiErrorResponse(
            message = exception.message ?: "Access denied"
        )
        return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(response)
    }
    @ExceptionHandler(ConflictException::class)
    fun handleConflictException(
        exception: ConflictException
    ): ResponseEntity<ApiErrorResponse> {

        val response = ApiErrorResponse(
            code = exception.code,
            message = exception.message ?: "Conflict occurred"
        )

        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response)
    }
    @ExceptionHandler(
        value = [
            PessimisticLockingFailureException::class,
            OptimisticLockingFailureException::class,
            PessimisticLockException::class,
            OptimisticLockException::class,
            LockTimeoutException::class
        ]
    )
    fun handleConcurrencyConflict(
        exception: RuntimeException
    ): ResponseEntity<ApiErrorResponse> {

        val response = ApiErrorResponse(
            code = "STOCK_CONFLICT",
            message = "Concurrent operation conflict. Please try again"
        )

        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response)
    }
    @ExceptionHandler(InsufficientStockException::class)
    fun handleInsufficientStock(
        exception: InsufficientStockException
    ): ResponseEntity<ApiErrorResponse> {

        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                ApiErrorResponse(
                    code = "INSUFFICIENT_STOCK",
                    message = exception.reason
                        ?: "Requested quantity is not available"
                )
            )
    }
}