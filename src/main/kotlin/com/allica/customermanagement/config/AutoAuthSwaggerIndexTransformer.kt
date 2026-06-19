package com.allica.customermanagement.config

import org.springdoc.core.properties.SwaggerUiConfigProperties
import org.springdoc.core.properties.SwaggerUiOAuthProperties
import org.springdoc.core.providers.ObjectMapperProvider
import org.springdoc.webflux.ui.SwaggerIndexPageTransformer
import org.springdoc.webflux.ui.SwaggerWelcomeCommon
import org.springframework.core.io.Resource
import org.springframework.stereotype.Component
import org.springframework.web.reactive.resource.ResourceTransformerChain
import org.springframework.web.reactive.resource.TransformedResource
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono
import java.nio.charset.StandardCharsets

/**
 * Makes Swagger UI apply the login token automatically.
 *
 * Extends springdoc's default [SwaggerIndexPageTransformer] so the standard `/swagger-ui.html`
 * keeps working unchanged; this only post-processes `swagger-initializer.js`, injecting a
 * `responseInterceptor` that watches for a successful `POST /api/auth/login`, reads the
 * `accessToken` from the response, and registers it as the `bearerAuth` credential — so the
 * user no longer has to copy the token into the Authorize dialog. `persistAuthorization` is
 * also enabled so the token survives a page reload.
 */
@Component
class AutoAuthSwaggerIndexTransformer(
    swaggerUiConfig: SwaggerUiConfigProperties,
    swaggerUiOAuthProperties: SwaggerUiOAuthProperties,
    swaggerWelcomeCommon: SwaggerWelcomeCommon,
    objectMapperProvider: ObjectMapperProvider,
) : SwaggerIndexPageTransformer(
    swaggerUiConfig,
    swaggerUiOAuthProperties,
    swaggerWelcomeCommon,
    objectMapperProvider,
) {
    override fun transform(
        exchange: ServerWebExchange,
        resource: Resource,
        transformerChain: ResourceTransformerChain,
    ): Mono<Resource> =
        super.transform(exchange, resource, transformerChain).map { transformed ->
            if (resource.filename != "swagger-initializer.js") {
                return@map transformed
            }
            val content = transformed.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            if (!content.contains(BUNDLE_ANCHOR) || content.contains("responseInterceptor")) {
                transformed
            } else {
                val patched = content.replaceFirst(BUNDLE_ANCHOR, BUNDLE_ANCHOR + "\n" + AUTO_AUTH_SNIPPET)
                TransformedResource(resource, patched.toByteArray(StandardCharsets.UTF_8))
            }
        }

    companion object {
        private const val BUNDLE_ANCHOR = "SwaggerUIBundle({"

        /** Injected as the first properties of the SwaggerUIBundle config object. */
        private val AUTO_AUTH_SNIPPET = """
            persistAuthorization: true,
            responseInterceptor: function (res) {
              try {
                if (res && res.url && res.url.indexOf('/api/auth/login') !== -1 && res.status === 200) {
                  var data = res.obj || (res.text ? JSON.parse(res.text) : null);
                  var token = data && data.accessToken;
                  if (token && window.ui) {
                    window.ui.authActions.authorize({
                      bearerAuth: { name: 'bearerAuth', schema: { type: 'http', scheme: 'bearer', bearerFormat: 'JWT' }, value: token }
                    });
                    console.info('[swagger] bearer token applied from login response');
                  }
                }
              } catch (e) { console.warn('[swagger] auto-auth failed:', e); }
              return res;
            },
        """.trimIndent()
    }
}
