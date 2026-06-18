package com.allica.customermanagement.ratelimit

import kotlin.math.ceil

data class ConsumeResult(
    val allowed: Boolean,
    val remaining: Long,
    val retryAfterSeconds: Long,
)

/**
 * A small thread-safe token bucket with greedy (continuous) refill. It is in-memory and
 * single-instance; a distributed deployment would back this with Redis or similar.
 *
 * [nowNanos] is injectable so the refill behaviour can be tested deterministically.
 */
class TokenBucket(
    private val capacity: Long,
    private val refillTokens: Long,
    private val refillPeriodNanos: Long,
    private val nowNanos: () -> Long = System::nanoTime,
) {
    private var availableTokens: Double = capacity.toDouble()
    private var lastRefillNanos: Long = nowNanos()

    @Synchronized
    fun tryConsume(): ConsumeResult {
        refill()
        if (availableTokens >= 1.0) {
            availableTokens -= 1.0
            return ConsumeResult(allowed = true, remaining = availableTokens.toLong(), retryAfterSeconds = 0)
        }
        val tokensNeeded = 1.0 - availableTokens
        val nanosToWait = tokensNeeded * refillPeriodNanos / refillTokens
        val secondsToWait = ceil(nanosToWait / 1_000_000_000.0).toLong().coerceAtLeast(1)
        return ConsumeResult(allowed = false, remaining = 0, retryAfterSeconds = secondsToWait)
    }

    private fun refill() {
        val now = nowNanos()
        val elapsedNanos = now - lastRefillNanos
        if (elapsedNanos <= 0) return
        val refilled = elapsedNanos.toDouble() / refillPeriodNanos * refillTokens
        availableTokens = (availableTokens + refilled).coerceAtMost(capacity.toDouble())
        lastRefillNanos = now
    }
}
