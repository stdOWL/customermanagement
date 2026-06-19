package com.allica.customermanagement.auth

import com.allica.customermanagement.security.JwtService
import com.allica.customermanagement.user.AppUserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

/**
 * Thrown when authentication fails, mapped to HTTP 401 with a generic message that
 * does not reveal whether the username or the password was wrong.
 */
class InvalidCredentialsException :
    ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password")

/**
 * Handles authentication and password management: verifying credentials, issuing JWTs,
 * and changing a user's password.
 */
@Service
class AuthService(
    private val users: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
) {
    // Precomputed once at startup. Unknown-user logins are verified against this so every
    // attempt does the same BCrypt work, preventing username enumeration via timing.
    private val dummyHash = passwordEncoder.encode("invalid-credentials-placeholder")

    /**
     * Authenticates a user and issues an access token.
     *
     * Performs the same BCrypt work on every attempt — even for unknown or disabled accounts —
     * so response timing cannot be used to enumerate usernames.
     *
     * @param request the submitted username and password.
     * @return a [LoginResponse] containing a freshly issued JWT and account metadata.
     * @throws InvalidCredentialsException if the user does not exist, is disabled, or the password does not match.
     */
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

    /**
     * Changes the password of the given user after verifying their current password.
     *
     * @param username the username of the account whose password is being changed.
     * @param request the current password (for authorization) and the desired new password.
     * @throws ResponseStatusException with HTTP 400 if the new password equals the current one,
     * or if the supplied current password is incorrect.
     * @throws InvalidCredentialsException if no user with the given username exists.
     */
    suspend fun changePassword(username: String, request: ChangePasswordRequest) {
        if (request.newPassword == request.currentPassword) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different from the current one")
        }
        val user = users.findByUsername(username) ?: throw InvalidCredentialsException()
        val currentMatches = withContext(Dispatchers.Default) {
            passwordEncoder.matches(request.currentPassword, user.passwordHash)
        }
        if (!currentMatches) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect")
        }
        val newHash = withContext(Dispatchers.Default) { passwordEncoder.encode(request.newPassword) }
        users.updatePasswordHash(user.id, newHash)
    }
}
