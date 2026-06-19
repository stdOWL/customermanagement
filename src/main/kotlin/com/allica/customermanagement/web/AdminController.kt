package com.allica.customermanagement.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * REST endpoints restricted to administrators.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Administrator-only endpoints (require the ADMIN role).")
class AdminController {

    /**
     * Health-check endpoint confirming admin access.
     *
     * @return a status map indicating the call succeeded within the admin scope.
     */
    @GetMapping("/ping")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Admin ping",
        description = "A simple authorization probe that succeeds only for callers holding the ADMIN role.",
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Caller has the ADMIN role.",
                content = [
                    Content(
                        mediaType = "application/json",
                        examples = [ExampleObject(value = """{"status":"ok","scope":"admin"}""")],
                    ),
                ],
            ),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(responseCode = "403", description = "Authenticated but not an ADMIN.", content = [Content()]),
        ],
    )
    suspend fun ping(): Map<String, String> =
        mapOf("status" to "ok", "scope" to "admin")
}
