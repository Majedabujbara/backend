package com.university.backend.auth

import com.university.backend.person.Person
import com.university.backend.person.UserService
import com.university.backend.person.dtos.UpdateProfileRequest
import com.university.backend.person.dtos.UserResponse
import com.university.backend.security.CurrentUserProvider
import com.university.backend.security.JwtAuthenticatedUser
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

/** GET/PUT /api/users/me always use the signed-in user's id and email from the token. */
class UserControllerProfileTest {

    private val userService = mock(UserService::class.java)
    private val me = JwtAuthenticatedUser(userId = 27, email = "sara@gmail.com", role = "CUSTOMER", cafeteriaId = null)
    private val controller = UserController(
        userService = userService,
        currentUserProvider = object : CurrentUserProvider {
            override fun currentUserOrNull() = me
        }
    )

    private val profile = UserResponse(
        personId = 27, fullName = "Sara Ali", email = "sara@gmail.com",
        phone = "0791234567", roleName = "CUSTOMER"
    )

    @Test
    fun `get my profile returns the signed-in user's data`() {
        `when`(userService.getUserById(27)).thenReturn(profile)

        assertThat(controller.getMyProfile()).isEqualTo(profile)
        verify(userService).getUserById(27)
    }

    @Test
    fun `update my profile edits only the signed-in user and keeps their email`() {
        `when`(userService.edit(27, "Sara Ahmad", "0781234567", "sara@gmail.com")).thenReturn(Person())
        `when`(userService.getUserById(27)).thenReturn(profile.copy(fullName = "Sara Ahmad", phone = "0781234567"))

        val response = controller.updateMyProfile(UpdateProfileRequest(fullName = "Sara Ahmad", phone = "0781234567"))

        verify(userService).edit(27, "Sara Ahmad", "0781234567", "sara@gmail.com")
        assertThat(response.statusCode.value()).isEqualTo(200)
        assertThat(response.body!!["message"]).isEqualTo("Profile updated successfully")
        assertThat((response.body!!["user"] as UserResponse).fullName).isEqualTo("Sara Ahmad")
    }

    @Test
    fun `get my profile never looks at another user`() {
        `when`(userService.getUserById(27)).thenReturn(profile)

        controller.getMyProfile()

        verify(userService, never()).edit(anyLong(), anyString(), anyString(), anyString())
        verify(userService).getUserById(27)
    }
}
