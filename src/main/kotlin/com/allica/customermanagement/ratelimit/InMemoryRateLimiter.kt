package com.allica.customermanagement.ratelimit

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import reactor.core.publisher.Mono
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * In-process token-bucket limiter. Correct for a single instance (local/dev); each instance
 * keeps its own counters. Selected when `ratelimit.backend` is unset or `memory`.
 */
@Component
@ConditionalOnProperty(prefix = "ratelimit", name = ["backend"], havingValue = "memory", matchIfMissing = true)
class InMemoryRateLimiter : RateLimiter {

    private val buckets = ConcurrentHashMap<String, TokenBucket>()

    /**
     * Consumes a token from the in-process bucket for [key], creating the bucket on first use.
     *
     * @param key the bucket identifier.
     * @param capacity the bucket's maximum token count (used when the bucket is first created).
     * @param refillPeriod the period over which a full [capacity] worth of tokens is replenished.
     * @return the outcome of the attempt.
     */
    override fun tryConsume(key: String, capacity: Long, refillPeriod: Duration): Mono<ConsumeResult> =
        Mono.fromSupplier {
            buckets
                .computeIfAbsent(key) { TokenBucket(capacity, capacity, refillPeriod.toNanos()) }
                .tryConsume()
        }
}
