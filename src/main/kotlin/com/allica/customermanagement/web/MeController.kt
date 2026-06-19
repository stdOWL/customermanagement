package com.allica.customermanagement.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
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
@Schema(description = "Identity of the authenticated caller.")
data class MeResponse(
    @field:Schema(description = "Username (the JWT subject).", example = "admin")
    val username: String,
    @field:Schema(description = "Roles granted to the user.", example = "[\"ADMIN\"]")
    val roles: List<String>,
)

/**
 * REST endpoints exposing information about the currently authenticated user.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "User", description = "Information about the authenticated user.")
class MeController {

    /**
     * Returns the identity of the authenticated caller.
     *
     * @param jwt the validated bearer token of the current user.
     * @return the caller's username and granted roles.
     */
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(
        summary = "Get the current user",
        description = "Returns the username and roles of the caller, derived from the bearer token. Requires any authenticated role (USER or ADMIN).",
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "The authenticated user's identity.",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = MeResponse::class))],
            ),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
        ],
    )
    suspend fun me(@AuthenticationPrincipal jwt: Jwt): MeResponse {
        val roles = jwt.getClaimAsStringList("roles") ?: emptyList()
        return MeResponse(username = jwt.subject, roles = roles)
    }
}
