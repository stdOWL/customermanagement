package com.allica.customermanagement.auth

import io.swagger.v3.oas.annotations.security.SecurityRequirements
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/**
 * REST endpoints for authentication, exposed under `/api/auth`.
 */
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService,
) {
    /**
     * Authenticates a user and returns an access token.
     *
     * This is a public endpoint; [SecurityRequirements] overrides the global bearer
     * requirement so Swagger shows no lock here.
     *
     * @param request the login credentials.
     * @return a [LoginResponse] with the issued token and account metadata.
     */
    @SecurityRequirements
    @PostMapping("/login")
    suspend fun login(@Valid @RequestBody request: LoginRequest): LoginResponse =
        authService.login(request)

    /**
     * Changes the caller's own password.
     *
     * The target account is taken from the JWT subject, so any authenticated user can only
     * change their OWN password. Responds with HTTP 204 No Content on success.
     *
     * @param jwt the authenticated principal; its subject identifies the user.
     * @param request the current and new passwords.
     */
    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    suspend fun changePassword(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: ChangePasswordRequest,
    ) = authService.changePassword(jwt.subject, request)
}
