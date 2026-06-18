package com.allica.customermanagement.security

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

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
