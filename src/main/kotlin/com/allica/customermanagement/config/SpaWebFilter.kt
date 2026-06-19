package com.allica.customermanagement.config

import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebFilter
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono

/**
 * Serves the React single-page app for browser navigation routes.
 *
 * Any GET request that isn't an API/infra path and doesn't look like a static file
 * (no extension in the last segment) is forwarded to `/index.html`, so client-side routes
 * such as `/customers` survive a page refresh or a direct visit. Runs before Spring Security
 * so the rewritten `/index.html` is what gets authorized. API calls (under `/api`), Actuator,
 * Swagger, and real asset files (e.g. `assets/app.js`, `vite.svg`) are left untouched.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class SpaWebFilter : WebFilter {
    override fun filter(exchange: ServerWebExchange, chain: WebFilterChain): Mono<Void> {
        val request = exchange.request
        if (request.method == HttpMethod.GET && isSpaRoute(request.path.value())) {
            val rewritten = exchange.mutate()
                .request(request.mutate().path("/index.html").build())
                .build()
            return chain.filter(rewritten)
        }
        return chain.filter(exchange)
    }

    private fun isSpaRoute(path: String): Boolean {
        if (RESERVED_PREFIXES.any(path::startsWith)) return false
        // Static files carry an extension in the last segment; everything else is a SPA route.
        return !path.substringAfterLast('/').contains('.')
    }

    companion object {
        private val RESERVED_PREFIXES = listOf("/api", "/actuator", "/swagger", "/v3/", "/webjars")
    }
}
