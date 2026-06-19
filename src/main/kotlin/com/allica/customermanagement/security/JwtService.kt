package com.allica.customermanagement.security

import com.allica.customermanagement.user.AppUser
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.Date

/**
 * A freshly minted JWT together with its expiry metadata.
 *
 * @property token the serialized, signed JWT.
 * @property expiresAt the absolute instant at which the token expires.
 * @property expiresInSeconds the token lifetime in seconds, suitable for an `expires_in` response field.
 */
data class IssuedToken(val token: String, val expiresAt: Instant, val expiresInSeconds: Long)

/**
 * Mints signed JWT access tokens for authenticated users using HS256.
 */
@Service
class JwtService(private val properties: JwtProperties) {

    private val signer = MACSigner(properties.secret.toByteArray(Charsets.UTF_8))

    /**
     * Issues a signed JWT for the given user, embedding the username as the subject, the
     * configured issuer, and the user's role in a `roles` claim.
     *
     * @param user the authenticated user to issue a token for.
     * @return the signed token plus its expiry metadata.
     */
    fun issue(user: AppUser): IssuedToken {
        val now = Instant.now()
        val expiresAt = now.plus(properties.expiration)
        val claims = JWTClaimsSet.Builder()
            .subject(user.username)
            .issuer(properties.issuer)
            .issueTime(Date.from(now))
            .expirationTime(Date.from(expiresAt))
            .claim("roles", listOf(user.role.name))
            .build()
        val jwt = SignedJWT(JWSHeader(JWSAlgorithm.HS256), claims)
        jwt.sign(signer)
        return IssuedToken(jwt.serialize(), expiresAt, properties.expiration.seconds)
    }
}
