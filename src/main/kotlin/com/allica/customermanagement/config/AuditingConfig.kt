package com.allica.customermanagement.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.domain.ReactiveAuditorAware
import org.springframework.data.r2dbc.config.EnableR2dbcAuditing
import org.springframework.security.core.context.ReactiveSecurityContextHolder

/**
 * Enables Spring Data R2DBC auditing. The auditor (current username) is resolved from the
 * reactive security context and stamped onto @CreatedBy / @LastModifiedBy fields on save.
 */
@Configuration
@EnableR2dbcAuditing
class AuditingConfig {

    /**
     * Supplies the current auditor for R2DBC auditing.
     *
     * @return an auditor resolving the authenticated username, falling back to `"system"` when
     * no security context is present (e.g. background or startup operations).
     */
    @Bean
    fun auditorAware(): ReactiveAuditorAware<String> = ReactiveAuditorAware {
        ReactiveSecurityContextHolder.getContext()
            .map { it.authentication.name }
            .defaultIfEmpty("system")
    }
}
