package com.allica.customermanagement.web

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin")
class AdminController {

    @GetMapping("/ping")
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun ping(): Map<String, String> =
        mapOf("status" to "ok", "scope" to "admin")
}
