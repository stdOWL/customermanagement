package com.allica.customermanagement.ratelimit

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InMemoryRateLimiterTest {

    private val limiter = InMemoryRateLimiter()
    private val oneMinute = Duration.ofMinutes(1)

    @Test
    fun `different keys are limited independently`() {
        assertTrue(limiter.tryConsume("a", capacity = 1, refillPeriod = oneMinute).block()!!.allowed)
        assertFalse(limiter.tryConsume("a", capacity = 1, refillPeriod = oneMinute).block()!!.allowed)

        // A different key still has its full allowance.
        assertTrue(limiter.tryConsume("b", capacity = 1, refillPeriod = oneMinute).block()!!.allowed)
    }
}
