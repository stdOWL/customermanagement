package com.allica.customermanagement.ratelimit

import reactor.core.publisher.Mono
import java.time.Duration

/**
 * Strategy for consuming one rate-limit token for a key. Reactive so backends can be
 * non-blocking (e.g. Redis). Implementations are selected via `ratelimit.backend`.
 */
interface RateLimiter {
    fun tryConsume(key: String, capacity: Long, refillPeriod: Duration): Mono<ConsumeResult>
}
