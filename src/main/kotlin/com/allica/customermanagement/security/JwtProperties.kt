package com.allica.customermanagement.security

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * Configuration for JWT minting and validation, bound from the `security.jwt.*` properties.
 *
 * The secret is validated on construction: it must be non-blank and at least 32 bytes so it
 * meets the minimum key length required by HS256.
 *
 * @property secret the HS256 signing secret; supply via the `JWT_SECRET` environment variable.
 * @property expiration how long issued tokens remain valid (default 1 hour).
 * @property issuer the `iss` claim placed on minted tokens and enforced on validation.
 */
@ConfigurationProperties(prefix = "security.jwt")
data class JwtProperties(
    val secret: String,
    val expiration: Duration = Duration.ofHours(1),
    val issuer: String = "customermanagement",
) {
    init {
        require(secret.isNotBlank()) {
            "security.jwt.secret must be set (provide the JWT_SECRET environment variable)"
        }
        require(secret.toByteArray(Charsets.UTF_8).size >= 32) {
            "security.jwt.secret must be at least 32 bytes for HS256"
        }
    }
}
