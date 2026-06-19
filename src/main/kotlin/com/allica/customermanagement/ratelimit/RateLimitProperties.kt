package com.allica.customermanagement.ratelimit

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * Configuration for the per-IP rate limiter, bound from the `ratelimit.*` properties.
 *
 * @property enabled whether rate limiting is active.
 * @property trustForwardedFor whether to trust the `X-Forwarded-For` header; only enable when
 *   behind a known proxy/ingress that sets it, otherwise a client could spoof it to dodge limits.
 * @property auth the strict tier applied to the authentication endpoints (brute-force protection).
 * @property general the looser tier applied to all other (non-excluded) endpoints.
 */
@ConfigurationProperties(prefix = "ratelimit")
data class RateLimitProperties(
    val enabled: Boolean = true,
    /** Only trust the X-Forwarded-For header when behind a known proxy/ingress that sets it. */
    val trustForwardedFor: Boolean = false,
    /** Strict limit applied to the authentication endpoints (brute-force protection). */
    val auth: Tier = Tier(capacity = 10, refillPeriod = Duration.ofMinutes(1)),
    /** Looser limit applied to all other (non-excluded) endpoints. */
    val general: Tier = Tier(capacity = 100, refillPeriod = Duration.ofMinutes(1)),
) {
    /**
     * A single rate-limit tier.
     *
     * @property capacity the maximum number of requests allowed in a burst.
     * @property refillPeriod the period over which a full [capacity] worth of tokens is replenished.
     */
    data class Tier(
        val capacity: Long,
        val refillPeriod: Duration,
    )
}
