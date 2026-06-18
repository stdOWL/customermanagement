package com.allica.customermanagement.customer

import jakarta.validation.Valid
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/customers")
class CustomerController(
    private val service: CustomerService,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun create(@Valid @RequestBody request: CustomerRequest): CustomerResponse =
        CustomerResponse.from(service.create(request))

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    suspend fun get(@PathVariable id: UUID): CustomerResponse =
        CustomerResponse.from(service.get(id))

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    suspend fun list(
        @RequestParam(required = false) search: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "createdAt,desc") sort: String,
    ): PageResponse<CustomerResponse> =
        service.search(search, page.coerceAtLeast(0), size.coerceIn(1, 100), parseSort(sort))

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: CustomerRequest,
    ): CustomerResponse = CustomerResponse.from(service.update(id, request))

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun delete(@PathVariable id: UUID) = service.delete(id)

    private fun parseSort(sort: String): Sort {
        val parts = sort.split(",")
        val field = parts.firstOrNull()?.takeIf { it in SORTABLE_FIELDS } ?: "createdAt"
        val direction = if (parts.getOrNull(1).equals("asc", ignoreCase = true)) {
            Sort.Direction.ASC
        } else {
            Sort.Direction.DESC
        }
        return Sort.by(direction, field)
    }

    companion object {
        private val SORTABLE_FIELDS = setOf("firstName", "lastName", "email", "createdAt")
    }
}
