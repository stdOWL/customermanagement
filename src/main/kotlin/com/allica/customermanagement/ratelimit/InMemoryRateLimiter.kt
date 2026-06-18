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

    override fun tryConsume(key: String, capacity: Long, refillPeriod: Duration): Mono<ConsumeResult> =
        Mono.fromSupplier {
            buckets
                .computeIfAbsent(key) { TokenBucket(capacity, capacity, refillPeriod.toNanos()) }
                .tryConsume()
        }
}
