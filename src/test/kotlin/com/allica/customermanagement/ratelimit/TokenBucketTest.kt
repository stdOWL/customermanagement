package com.allica.customermanagement.ratelimit

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TokenBucketTest {

    private var now = 0L
    private val minuteNanos = Duration.ofMinutes(1).toNanos()

    private fun bucket(capacity: Long, refillTokens: Long = capacity) =
        TokenBucket(capacity, refillTokens, minuteNanos) { now }

    @Test
    fun `allows requests up to capacity then blocks`() {
        val bucket = bucket(capacity = 2)

        assertTrue(bucket.tryConsume().allowed)
        assertTrue(bucket.tryConsume().allowed)

        val blocked = bucket.tryConsume()
        assertFalse(blocked.allowed)
        assertTrue(blocked.retryAfterSeconds >= 1)
    }

    @Test
    fun `reports remaining tokens`() {
        val bucket = bucket(capacity = 3)

        assertEquals(2, bucket.tryConsume().remaining)
        assertEquals(1, bucket.tryConsume().remaining)
        assertEquals(0, bucket.tryConsume().remaining)
    }

    @Test
    fun `refills over time`() {
        val bucket = bucket(capacity = 1)

        assertTrue(bucket.tryConsume().allowed)
        assertFalse(bucket.tryConsume().allowed)

        now += minuteNanos // a full refill period passes

        assertTrue(bucket.tryConsume().allowed)
    }

    @Test
    fun `does not refill beyond capacity`() {
        val bucket = bucket(capacity = 2)

        now += minuteNanos * 10 // far more than one period passes

        assertTrue(bucket.tryConsume().allowed)
        assertTrue(bucket.tryConsume().allowed)
        assertFalse(bucket.tryConsume().allowed) // still capped at 2
    }
}
