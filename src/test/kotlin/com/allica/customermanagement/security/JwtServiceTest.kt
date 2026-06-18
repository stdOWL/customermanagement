package com.allica.customermanagement.security

import com.allica.customermanagement.user.AppUser
import com.allica.customermanagement.user.Role
import com.nimbusds.jose.crypto.MACVerifier
import com.nimbusds.jwt.SignedJWT
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.Date
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class JwtServiceTest {

    private val properties = JwtProperties(
        secret = "unit-test-secret-that-is-definitely-at-least-32-bytes-long",
        expiration = Duration.ofHours(1),
        issuer = "test-issuer",
    )
    private val jwtService = JwtService(properties)

    private fun user(role: Role) =
        AppUser(UUID.randomUUID(), "alice", "stored-hash", role, enabled = true)

    @Test
    fun `issues a signed token carrying subject, roles, issuer and expiry`() {
        val before = Instant.now()
        val issued = jwtService.issue(user(Role.ADMIN))

        val parsed = SignedJWT.parse(issued.token)
        assertTrue(
            parsed.verify(MACVerifier(properties.secret.toByteArray())),
            "token must be verifiable with the signing secret",
        )

        val claims = parsed.jwtClaimsSet
        assertEquals("alice", claims.subject)
        assertEquals("test-issuer", claims.issuer)
        assertEquals(listOf("ADMIN"), claims.getStringListClaim("roles"))
        assertNotNull(claims.expirationTime)
        assertTrue(claims.expirationTime.after(Date.from(before.plus(Duration.ofMinutes(59)))))
        assertEquals(issued.expiresAt.epochSecond, claims.expirationTime.toInstant().epochSecond)
        assertEquals(3600, issued.expiresInSeconds)
    }

    @Test
    fun `encodes the USER role`() {
        val issued = jwtService.issue(user(Role.USER))
        val claims = SignedJWT.parse(issued.token).jwtClaimsSet
        assertEquals(listOf("USER"), claims.getStringListClaim("roles"))
    }

    @Test
    fun `token signed with our secret does not verify under a different secret`() {
        val issued = jwtService.issue(user(Role.USER))
        val parsed = SignedJWT.parse(issued.token)
        val otherSecret = "a-completely-different-secret-also-32-bytes-plus-long".toByteArray()
        assertFalse(parsed.verify(MACVerifier(otherSecret)))
    }
}
