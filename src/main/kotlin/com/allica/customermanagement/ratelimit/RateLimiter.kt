package com.allica.customermanagement.ratelimit

import reactor.core.publisher.Mono
import java.time.Duration

/**
 * Strategy for consuming one rate-limit token for a key. Reactive so backends can be
 * non-blocking (e.g. Redis). Implementations are selected via `ratelimit.backend`.
 */
interface RateLimiter {
    /**
     * Attempts to consume one token from the bucket identified by [key].
     *
     * @param key the bucket identifier (e.g. a per-IP or per-endpoint key).
     * @param capacity the maximum number of tokens the bucket holds.
     * @param refillPeriod the period over which a full [capacity] worth of tokens is replenished.
     * @return the outcome of the attempt, including whether it was allowed and any retry hint.
     */
    fun tryConsume(key: String, capacity: Long, refillPeriod: Duration): Mono<ConsumeResult>
}
