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

/**
 * REST controller exposing CRUD and search endpoints for customers under `/api/customers`.
 */
@RestController
@RequestMapping("/api/customers")
class CustomerController(
    private val service: CustomerService,
) {
    /**
     * Creates a new customer and returns it with a 201 Created status.
     *
     * @param request the validated customer details to create.
     * @return the created customer.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun create(@Valid @RequestBody request: CustomerRequest): CustomerResponse =
        CustomerResponse.from(service.create(request))

    /**
     * Retrieves a single customer by id.
     *
     * @param id the customer identifier.
     * @return the matching customer.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    suspend fun get(@PathVariable id: UUID): CustomerResponse =
        CustomerResponse.from(service.get(id))

    /**
     * Returns a page of customers, optionally filtered by a free-text search term.
     *
     * @param search optional term matched against first name, last name, and email.
     * @param page zero-based page index; coerced to be non-negative.
     * @param size page size; coerced into the range 1..100.
     * @param sort sort expression in `field,direction` form (e.g. `createdAt,desc`).
     * @return a page of matching customers.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    suspend fun list(
        @RequestParam(required = false) search: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "createdAt,desc") sort: String,
    ): PageResponse<CustomerResponse> =
        service.search(search, page.coerceAtLeast(0), size.coerceIn(1, 100), parseSort(sort))

    /**
     * Updates an existing customer and returns the updated record.
     *
     * @param id the identifier of the customer to update.
     * @param request the validated replacement customer details.
     * @return the updated customer.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: CustomerRequest,
    ): CustomerResponse = CustomerResponse.from(service.update(id, request))

    /**
     * Deletes a customer by id, responding with 204 No Content.
     *
     * @param id the identifier of the customer to delete.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    suspend fun delete(@PathVariable id: UUID) = service.delete(id)

    private fun parseSort(sort: String): Sort {
        val parts = sort.split(",")
        val field = parts.firstOrNull()?.takeIf { it in SORTABLE_FIELDS } ?: "createdAt"
        val direction = Sort.Direction.fromOptionalString(parts.getOrNull(1) ?: "")
            .orElse(Sort.Direction.DESC)
        return Sort.by(direction, field)
    }

    companion object {
        private val SORTABLE_FIELDS = setOf("firstName", "lastName", "email", "createdAt")
    }
}
