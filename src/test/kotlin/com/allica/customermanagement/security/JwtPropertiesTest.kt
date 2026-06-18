package com.allica.customermanagement.security

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class JwtPropertiesTest {

    @Test
    fun `rejects a blank secret`() {
        assertFailsWith<IllegalArgumentException> {
            JwtProperties(secret = "   ")
        }
    }

    @Test
    fun `rejects a secret shorter than 32 bytes`() {
        assertFailsWith<IllegalArgumentException> {
            JwtProperties(secret = "too-short-secret")
        }
    }

    @Test
    fun `accepts a secret of at least 32 bytes and applies defaults`() {
        val properties = JwtProperties(secret = "this-secret-is-definitely-at-least-32-bytes-long")

        assertEquals(Duration.ofHours(1), properties.expiration)
        assertEquals("customermanagement", properties.issuer)
    }
}
