package com.allica.customermanagement.auth

import io.swagger.v3.oas.annotations.security.SecurityRequirements
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService,
) {
    // Public endpoint: override the global bearer requirement so Swagger shows no lock here.
    @SecurityRequirements
    @PostMapping("/login")
    suspend fun login(@Valid @RequestBody request: LoginRequest): LoginResponse =
        authService.login(request)
}
