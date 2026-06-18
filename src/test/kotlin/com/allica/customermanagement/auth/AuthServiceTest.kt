package com.allica.customermanagement.auth

import com.allica.customermanagement.security.IssuedToken
import com.allica.customermanagement.security.JwtService
import com.allica.customermanagement.user.AppUser
import com.allica.customermanagement.user.AppUserRepository
import com.allica.customermanagement.user.Role
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AuthServiceTest {

    private val users = mockk<AppUserRepository>()
    private val passwordEncoder = mockk<PasswordEncoder>()
    private val jwtService = mockk<JwtService>()
    private lateinit var authService: AuthService

    private val storedUser =
        AppUser(UUID.randomUUID(), "alice", "stored-hash", Role.ADMIN, enabled = true)

    @BeforeEach
    fun setUp() {
        // AuthService precomputes a dummy hash at construction (for constant-time logins).
        every { passwordEncoder.encode(any()) } returns "dummy-hash"
        authService = AuthService(users, passwordEncoder, jwtService)
    }

    @Test
    fun `successful login returns a bearer token, username and role`() = runTest {
        coEvery { users.findByUsername("alice") } returns storedUser
        every { passwordEncoder.matches("correct-pw", "stored-hash") } returns true
        every { jwtService.issue(storedUser) } returns
            IssuedToken("signed-token", Instant.now().plusSeconds(3600), 3600)

        val response = authService.login(LoginRequest("alice", "correct-pw"))

        assertEquals("signed-token", response.accessToken)
        assertEquals("Bearer", response.tokenType)
        assertEquals("alice", response.username)
        assertEquals("ADMIN", response.role)
        assertEquals(3600, response.expiresIn)
    }

    @Test
    fun `unknown user is rejected`() = runTest {
        coEvery { users.findByUsername("ghost") } returns null
        every { passwordEncoder.matches(any(), any()) } returns false

        assertFailsWith<InvalidCredentialsException> {
            authService.login(LoginRequest("ghost", "whatever"))
        }
    }

    @Test
    fun `wrong password is rejected`() = runTest {
        coEvery { users.findByUsername("alice") } returns storedUser
        every { passwordEncoder.matches("wrong-pw", "stored-hash") } returns false

        assertFailsWith<InvalidCredentialsException> {
            authService.login(LoginRequest("alice", "wrong-pw"))
        }
    }

    @Test
    fun `disabled account is rejected even with a correct password`() = runTest {
        coEvery { users.findByUsername("alice") } returns storedUser.copy(enabled = false)
        every { passwordEncoder.matches(any(), any()) } returns true

        assertFailsWith<InvalidCredentialsException> {
            authService.login(LoginRequest("alice", "correct-pw"))
        }
    }

    @Test
    fun `unknown user still runs a password check to avoid timing enumeration`() = runTest {
        coEvery { users.findByUsername("ghost") } returns null
        every { passwordEncoder.matches(any(), any()) } returns false

        assertFailsWith<InvalidCredentialsException> {
            authService.login(LoginRequest("ghost", "whatever"))
        }
        // BCrypt is exercised against the dummy hash even though the user does not exist.
        verify { passwordEncoder.matches("whatever", "dummy-hash") }
    }

    @Test
    fun `no token is issued when authentication fails`() = runTest {
        coEvery { users.findByUsername("alice") } returns storedUser
        every { passwordEncoder.matches(any(), any()) } returns false

        assertFailsWith<InvalidCredentialsException> {
            authService.login(LoginRequest("alice", "wrong-pw"))
        }
        verify(exactly = 0) { jwtService.issue(any()) }
    }
}
