package com.allica.customermanagement.ratelimit

import org.junit.jupiter.api.Test
import org.springframework.data.redis.connection.RedisStandaloneConfiguration
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName
import java.time.Duration
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Testcontainers(disabledWithoutDocker = true)
class RedisRateLimiterTest {

    companion object {
        @Container
        @JvmStatic
        val redis: GenericContainer<*> =
            GenericContainer(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379)
    }

    private fun withLimiter(block: (RedisRateLimiter) -> Unit) {
        val factory = LettuceConnectionFactory(
            RedisStandaloneConfiguration(redis.host, redis.getMappedPort(6379)),
        )
        factory.afterPropertiesSet()
        factory.start()
        try {
            block(RedisRateLimiter(ReactiveStringRedisTemplate(factory)))
        } finally {
            factory.destroy()
        }
    }

    @Test
    fun `allows up to capacity then blocks`() = withLimiter { limiter ->
        val period = Duration.ofMinutes(1)
        repeat(3) {
            assertTrue(limiter.tryConsume("allow-bucket", capacity = 3, refillPeriod = period).block()!!.allowed)
        }

        val blocked = limiter.tryConsume("allow-bucket", capacity = 3, refillPeriod = period).block()!!
        assertFalse(blocked.allowed)
        assertTrue(blocked.retryAfterSeconds >= 1)
    }

    @Test
    fun `different keys are limited independently`() = withLimiter { limiter ->
        val period = Duration.ofMinutes(1)
        assertTrue(limiter.tryConsume("k1", capacity = 1, refillPeriod = period).block()!!.allowed)
        assertFalse(limiter.tryConsume("k1", capacity = 1, refillPeriod = period).block()!!.allowed)

        assertTrue(limiter.tryConsume("k2", capacity = 1, refillPeriod = period).block()!!.allowed)
    }
}
