package com.allica.customermanagement.security

import com.allica.customermanagement.user.AppUserRepository
import kotlinx.coroutines.reactor.mono
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.ReactiveUserDetailsService
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono

/**
 * Loads users for Spring Security. Not used by the login endpoint (which authenticates
 * directly), but it keeps Spring Boot from generating a default in-memory user and is the
 * natural seam for future username/password authentication needs.
 */
@Service
class AppUserDetailsService(
    private val users: AppUserRepository,
) : ReactiveUserDetailsService {

    /**
     * Looks up a user by username and maps it to Spring Security [UserDetails].
     *
     * @param username the username to look up.
     * @return the user's details, or an empty [Mono] if no such user exists.
     */
    override fun findByUsername(username: String): Mono<UserDetails> = mono {
        val user = users.findByUsername(username) ?: return@mono null
        User.withUsername(user.username)
            .password(user.passwordHash)
            .authorities(SimpleGrantedAuthority("ROLE_${user.role.name}"))
            .disabled(!user.enabled)
            .build()
    }
}
