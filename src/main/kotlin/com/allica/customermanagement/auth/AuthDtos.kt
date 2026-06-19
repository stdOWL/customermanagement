package com.allica.customermanagement.auth

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/**
 * Credentials submitted to the login endpoint.
 *
 * @property username the account username; must not be blank.
 * @property password the account password; must not be blank.
 */
data class LoginRequest(
    @field:NotBlank
    val username: String,
    @field:NotBlank
    val password: String,
)

/**
 * Result of a successful authentication, carrying the issued access token and account metadata.
 *
 * @property accessToken the signed JWT to send as a bearer token on subsequent requests.
 * @property tokenType the token scheme, always `"Bearer"`.
 * @property expiresIn the token lifetime in seconds.
 * @property username the authenticated user's username.
 * @property role the authenticated user's role name.
 */
data class LoginResponse(
    val accessToken: String,
    val tokenType: String,
    val expiresIn: Long,
    val username: String,
    val role: String,
)

/**
 * Payload for changing the authenticated user's own password.
 *
 * @property currentPassword the user's existing password, used to authorize the change; must not be blank.
 * @property newPassword the replacement password; must not be blank and must be 8–100 characters.
 */
data class ChangePasswordRequest(
    @field:NotBlank
    val currentPassword: String,
    @field:NotBlank
    @field:Size(min = 8, max = 100)
    val newPassword: String,
)
