package com.allica.customermanagement.ratelimit

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import org.springframework.data.redis.core.script.RedisScript
import org.springframework.stereotype.Component
import reactor.core.publisher.Mono
import java.time.Duration

/**
 * Distributed token-bucket limiter backed by Redis, so all instances share one set of
 * counters. The whole check-refill-consume step runs atomically in a Lua script. Selected
 * when `ratelimit.backend=redis`.
 */
@Component
@ConditionalOnProperty(prefix = "ratelimit", name = ["backend"], havingValue = "redis")
class RedisRateLimiter(
    private val redis: ReactiveStringRedisTemplate,
) : RateLimiter {

    @Suppress("UNCHECKED_CAST")
    private val script = RedisScript.of(LUA, List::class.java) as RedisScript<List<*>>

    /**
     * Consumes a token from the shared Redis-backed bucket for [key] by running the atomic Lua
     * script, so check, refill, and consume happen as a single operation across all instances.
     *
     * @param key the bucket identifier; stored under the `ratelimit:` Redis key prefix.
     * @param capacity the bucket's maximum token count.
     * @param refillPeriod the period over which a full [capacity] worth of tokens is replenished.
     * @return the outcome of the attempt.
     */
    override fun tryConsume(key: String, capacity: Long, refillPeriod: Duration): Mono<ConsumeResult> {
        val args = listOf(
            capacity.toString(),
            capacity.toString(),
            refillPeriod.toMillis().toString(),
            System.currentTimeMillis().toString(),
        )
        return redis.execute(script, listOf("ratelimit:$key"), args)
            .next()
            .map { row ->
                ConsumeResult(
                    allowed = row[0].toLongValue() == 1L,
                    remaining = row[1].toLongValue(),
                    retryAfterSeconds = row[2].toLongValue(),
                )
            }
    }

    private fun Any?.toLongValue(): Long = when (this) {
        is Number -> this.toLong()
        is String -> this.toLong()
        else -> 0L
    }

    companion object {
        // Atomic token bucket. ARGV: capacity, refillTokens, refillPeriodMillis, nowMillis.
        private val LUA = """
            local capacity = tonumber(ARGV[1])
            local refillTokens = tonumber(ARGV[2])
            local refillPeriod = tonumber(ARGV[3])
            local now = tonumber(ARGV[4])

            local stored = redis.call('HMGET', KEYS[1], 'tokens', 'ts')
            local tokens = tonumber(stored[1])
            local ts = tonumber(stored[2])
            if tokens == nil then
                tokens = capacity
                ts = now
            end

            local elapsed = now - ts
            if elapsed > 0 then
                tokens = math.min(capacity, tokens + (elapsed / refillPeriod) * refillTokens)
                ts = now
            end

            local allowed = 0
            local retryAfter = 0
            if tokens >= 1 then
                tokens = tokens - 1
                allowed = 1
            else
                local needed = 1 - tokens
                retryAfter = math.ceil((needed * refillPeriod / refillTokens) / 1000)
                if retryAfter < 1 then retryAfter = 1 end
            end

            redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', ts)
            redis.call('PEXPIRE', KEYS[1], refillPeriod * 2)

            return { allowed, math.floor(tokens), retryAfter }
        """.trimIndent()
    }
}
