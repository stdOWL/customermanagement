package com.allica.customermanagement.auth

import com.allica.customermanagement.security.JwtService
import com.allica.customermanagement.user.AppUserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

class InvalidCredentialsException :
    ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password")

@Service
class AuthService(
    private val users: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
) {
    // Precomputed once at startup. Unknown-user logins are verified against this so every
    // attempt does the same BCrypt work, preventing username enumeration via timing.
    private val dummyHash = passwordEncoder.encode("invalid-credentials-placeholder")

    suspend fun login(request: LoginRequest): LoginResponse {
        val user = users.findByUsername(request.username)
        // BCrypt is CPU-bound, so run it off the Netty event loop. Always run it (against a
        // dummy hash when the user is unknown) and don't short-circuit on `enabled`, so the
        // timing is the same whether or not the account exists.
        val passwordMatches = withContext(Dispatchers.Default) {
            passwordEncoder.matches(request.password, user?.passwordHash ?: dummyHash)
        }
        if (user == null || !user.enabled || !passwordMatches) {
            throw InvalidCredentialsException()
        }
        val issued = jwtService.issue(user)
        return LoginResponse(
            accessToken = issued.token,
            tokenType = "Bearer",
            expiresIn = issued.expiresInSeconds,
            username = user.username,
            role = user.role.name,
        )
    }
}
