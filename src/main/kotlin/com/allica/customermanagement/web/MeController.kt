package com.allica.customermanagement.web

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class MeResponse(
    val username: String,
    val roles: List<String>,
)

@RestController
@RequestMapping("/api")
class MeController {

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    suspend fun me(@AuthenticationPrincipal jwt: Jwt): MeResponse {
        val roles = jwt.getClaimAsStringList("roles") ?: emptyList()
        return MeResponse(username = jwt.subject, roles = roles)
    }
}
