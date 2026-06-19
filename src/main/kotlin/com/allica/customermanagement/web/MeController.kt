package com.allica.customermanagement.web

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Identity details of the authenticated caller.
 *
 * @property username the subject (`sub`) claim of the JWT identifying the user.
 * @property roles the roles granted to the user, taken from the JWT `roles` claim.
 */
data class MeResponse(
    val username: String,
    val roles: List<String>,
)

/**
 * REST endpoints exposing information about the currently authenticated user.
 */
@RestController
@RequestMapping("/api")
class MeController {

    /**
     * Returns the identity of the authenticated caller.
     *
     * @param jwt the validated bearer token of the current user.
     * @return the caller's username and granted roles.
     */
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    suspend fun me(@AuthenticationPrincipal jwt: Jwt): MeResponse {
        val roles = jwt.getClaimAsStringList("roles") ?: emptyList()
        return MeResponse(username = jwt.subject, roles = roles)
    }
}
