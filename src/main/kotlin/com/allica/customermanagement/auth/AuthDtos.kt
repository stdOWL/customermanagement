package com.allica.customermanagement.auth

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/**
 * Credentials submitted to the login endpoint.
 *
 * @property username the account username; must not be blank.
 * @property password the account password; must not be blank.
 */
@Schema(description = "Login credentials.")
data class LoginRequest(
    @field:Schema(description = "Account username.", example = "admin")
    @field:NotBlank
    val username: String,
    @field:Schema(description = "Account password.", example = "admin123")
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
@Schema(description = "Issued access token and account metadata.")
data class LoginResponse(
    @field:Schema(
        description = "Signed JWT to send as a bearer token (Authorization: Bearer <token>) on subsequent requests.",
        example = "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJjdXN0b21lcm1hbmFnZW1lbnQiLCJzdWIiOiJhZG1pbiIsInJvbGVzIjpbIkFETUlOIl0sImlhdCI6MTc4MTgzMjE2MCwiZXhwIjoxNzgxODM1NzYwfQ.G6CWqK4w_RSC7j3JpqQskO_aDnyszl8bbByeG-b2jQM",
    )
    val accessToken: String,
    @field:Schema(description = "Token scheme; always \"Bearer\".", example = "Bearer")
    val tokenType: String,
    @field:Schema(description = "Token lifetime in seconds.", example = "3600")
    val expiresIn: Long,
    @field:Schema(description = "Authenticated user's username.", example = "admin")
    val username: String,
    @field:Schema(description = "Authenticated user's role.", example = "ADMIN")
    val role: String,
)

/**
 * Payload for changing the authenticated user's own password.
 *
 * @property currentPassword the user's existing password, used to authorize the change; must not be blank.
 * @property newPassword the replacement password; must not be blank and must be 8–100 characters.
 */
@Schema(description = "Current and new password for a self-service password change.")
data class ChangePasswordRequest(
    @field:Schema(description = "The user's existing password, used to authorize the change.", example = "admin123")
    @field:NotBlank
    val currentPassword: String,
    @field:Schema(description = "The replacement password; must differ from the current one.", example = "newStrongPass1")
    @field:NotBlank
    @field:Size(min = 8, max = 100)
    val newPassword: String,
)
