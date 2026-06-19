package com.allica.customermanagement.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Configures the OpenAPI (Swagger) documentation for the service, including JWT bearer security.
 */
@Configuration
class OpenApiConfig {

    /**
     * Builds the OpenAPI definition with API metadata and a global JWT bearer security scheme.
     *
     * @return the configured [OpenAPI] specification served to Swagger UI and API clients.
     */
    @Bean
    fun customerManagementOpenApi(): OpenAPI {
        val bearer = "bearerAuth"
        return OpenAPI()
            .info(
                Info()
                    .title("Customer Management API")
                    .description("Authentication and customer management endpoints.")
                    .version("v1"),
            )
            // Applied globally so the Swagger UI "Authorize" button works on protected routes.
            .addSecurityItem(SecurityRequirement().addList(bearer))
            .components(
                Components().addSecuritySchemes(
                    bearer,
                    SecurityScheme()
                        .name(bearer)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT"),
                ),
            )
    }
}
