
package com.university.backend.auth

import com.university.backend.person.UserService
import com.university.backend.person.dtos.EditUserRequest
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import com.university.backend.person.dtos.ChangePasswordRequest
import org.springframework.security.core.Authentication

import com.university.backend.person.dtos.UpdateProfileRequest
import com.university.backend.person.dtos.UserResponse
import com.university.backend.security.CurrentUserProvider
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/users")
class UserController(
    private val userService: UserService,
    private val currentUserProvider: CurrentUserProvider
) {

    // Any signed-in user can see their own profile. The id comes from the token, not the URL.
    @GetMapping("/me")
    fun getMyProfile(): UserResponse {
        return userService.getUserById(currentUserProvider.userId)
    }

    // Any signed-in user can update their own name and phone.
    // The email is kept as it is: the token identifies the user by email.
    @PutMapping("/me")
    fun updateMyProfile(
        @Valid @RequestBody request: UpdateProfileRequest
    ): ResponseEntity<Map<String, Any>> {
        val me = currentUserProvider.currentUser()

        userService.edit(
            personId = me.userId,
            fullName = request.fullName,
            phone = request.phone,
            email = me.email
        )

        return ResponseEntity.ok(
            mapOf(
                "message" to "Profile updated successfully",
                "user" to userService.getUserById(me.userId)
            )
        )
    }

    // Only admins can edit users (employees and customers).
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    fun edit(
        @PathVariable id: Long,
        @Valid @RequestBody request: EditUserRequest
    ): ResponseEntity<Any> {

        val response = userService.edit(
            personId = id,
            fullName = request.fullName,
            phone = request.phone,
            email = request.email
        )

        return ResponseEntity.ok(
            mapOf("message" to "User updated successfully")
        )
    }


    @PutMapping("/change-password")
    fun changePassword(
        @Valid @RequestBody request: ChangePasswordRequest,
        authentication: Authentication
    ): ResponseEntity<Map<String, String>> {

        userService.changePassword(
            email = authentication.name,
            currentPassword = request.currentPassword,
            newPassword = request.newPassword,
            confirmPassword = request.confirmPassword
        )

        return ResponseEntity.ok(
            mapOf("message" to "Password changed successfully")
        )
    }


    // Only admins can view a user by id.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    fun getUserById(@PathVariable id: Long): UserResponse {
        return userService.getUserById(id)
    }


    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteUserById(@PathVariable id: Long) {
        userService.deleteUserById(id)
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    fun getAllUsers() : List<UserResponse> {
        return userService.getAllUsers()
    }

}
