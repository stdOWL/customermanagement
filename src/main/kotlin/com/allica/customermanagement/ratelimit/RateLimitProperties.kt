package com.allica.customermanagement.ratelimit

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "ratelimit")
data class RateLimitProperties(
    val enabled: Boolean = true,
    /** Strict limit applied to the authentication endpoints (brute-force protection). */
    val auth: Tier = Tier(capacity = 10, refillPeriod = Duration.ofMinutes(1)),
    /** Looser limit applied to all other (non-excluded) endpoints. */
    val general: Tier = Tier(capacity = 100, refillPeriod = Duration.ofMinutes(1)),
) {
    data class Tier(
        val capacity: Long,
        val refillPeriod: Duration,
    )
}
