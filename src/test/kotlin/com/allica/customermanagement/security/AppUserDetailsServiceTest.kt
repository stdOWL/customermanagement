package com.allica.customermanagement.security

import com.allica.customermanagement.user.AppUser
import com.allica.customermanagement.user.AppUserRepository
import com.allica.customermanagement.user.Role
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.reactor.awaitSingle
import kotlinx.coroutines.reactor.awaitSingleOrNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUserDetailsServiceTest {

    private val users = mockk<AppUserRepository>()
    private val service = AppUserDetailsService(users)

    @Test
    fun `loads an enabled user with the matching role authority`() = runTest {
        coEvery { users.findByUsername("alice") } returns
            AppUser(UUID.randomUUID(), "alice", "stored-hash", Role.ADMIN, enabled = true)

        val details = service.findByUsername("alice").awaitSingle()

        assertEquals("alice", details.username)
        assertEquals("stored-hash", details.password)
        assertTrue(details.isEnabled)
        assertTrue(details.authorities.any { it.authority == "ROLE_ADMIN" })
    }

    @Test
    fun `marks a disabled user as disabled`() = runTest {
        coEvery { users.findByUsername("bob") } returns
            AppUser(UUID.randomUUID(), "bob", "stored-hash", Role.USER, enabled = false)

        val details = service.findByUsername("bob").awaitSingle()

        assertFalse(details.isEnabled)
        assertTrue(details.authorities.any { it.authority == "ROLE_USER" })
    }

    @Test
    fun `emits empty when the user does not exist`() = runTest {
        coEvery { users.findByUsername("ghost") } returns null

        assertNull(service.findByUsername("ghost").awaitSingleOrNull())
    }
}
