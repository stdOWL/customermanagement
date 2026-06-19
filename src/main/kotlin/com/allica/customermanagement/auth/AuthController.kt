package com.allica.customermanagement.auth

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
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
@Tag(name = "Auth", description = "Login and self-service password management.")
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
    @Operation(
        summary = "Log in and obtain a JWT",
        description = "Public endpoint. Exchanges a username and password for a signed JWT bearer token. " +
            "Seeded demo accounts: admin / admin123 (ADMIN) and user / user123 (USER).",
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Authentication succeeded; returns the access token.",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = LoginResponse::class))],
            ),
            ApiResponse(
                responseCode = "400",
                description = "Username or password missing/blank.",
                content = [
                    Content(
                        mediaType = "application/problem+json",
                        examples = [ExampleObject(value = """{"type":"about:blank","title":"Bad Request","status":400,"detail":"Invalid request content.","instance":"/api/auth/login"}""")],
                    ),
                ],
            ),
            ApiResponse(
                responseCode = "401",
                description = "Invalid username or password.",
                content = [
                    Content(
                        mediaType = "application/problem+json",
                        examples = [ExampleObject(value = """{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Invalid username or password","instance":"/api/auth/login"}""")],
                    ),
                ],
            ),
            ApiResponse(
                responseCode = "429",
                description = "Too many login attempts; retry after the period in the Retry-After header.",
                content = [
                    Content(
                        mediaType = "application/problem+json",
                        examples = [ExampleObject(value = """{"type":"about:blank","title":"Too Many Requests","status":429,"detail":"Rate limit exceeded. Please retry later."}""")],
                    ),
                ],
            ),
        ],
    )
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
    @Operation(
        summary = "Change your own password",
        description = "Changes the password of the authenticated caller (the account is taken from the token, never the body). " +
            "The current password must be correct and the new password must differ from it.",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Password changed.", content = [Content()]),
            ApiResponse(
                responseCode = "400",
                description = "New password reuses the current one, fails the 8–100 length rule, or the current password is incorrect.",
                content = [
                    Content(
                        mediaType = "application/problem+json",
                        examples = [ExampleObject(value = """{"type":"about:blank","title":"Bad Request","status":400,"detail":"Current password is incorrect","instance":"/api/auth/change-password"}""")],
                    ),
                ],
            ),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
        ],
    )
    suspend fun changePassword(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: ChangePasswordRequest,
    ) = authService.changePassword(jwt.subject, request)
}
