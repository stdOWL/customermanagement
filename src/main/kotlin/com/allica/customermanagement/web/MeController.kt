package com.allica.customermanagement.web

import kotlinx.coroutines.reactor.awaitSingle
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.ReactiveSecurityContextHolder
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
    suspend fun me(): MeResponse {
        val context = ReactiveSecurityContextHolder.getContext().awaitSingle()
        val jwt = context.authentication.principal as Jwt
        val roles = jwt.getClaimAsStringList("roles") ?: emptyList()
        return MeResponse(username = jwt.subject, roles = roles)
    }
}
