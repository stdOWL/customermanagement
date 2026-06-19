package com.allica.customermanagement.customer

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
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

private const val NOT_FOUND_EXAMPLE =
    """{"type":"about:blank","title":"Not Found","status":404,"detail":"Customer 3fa85f64-5717-4562-b3fc-2c963f66afa6 not found","instance":"/api/customers/3fa85f64-5717-4562-b3fc-2c963f66afa6"}"""
private const val CONFLICT_EXAMPLE =
    """{"type":"about:blank","title":"Conflict","status":409,"detail":"A customer with that email already exists","instance":"/api/customers"}"""
private const val VALIDATION_EXAMPLE =
    """{"type":"about:blank","title":"Bad Request","status":400,"detail":"Invalid request content.","instance":"/api/customers"}"""

/**
 * REST controller exposing CRUD and search endpoints for customers under `/api/customers`.
 */
@RestController
@RequestMapping("/api/customers")
@Tag(name = "Customers", description = "Customer CRUD and search. ADMIN may write; any authenticated user may read.")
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
    @Operation(summary = "Create a customer", description = "Creates a customer. Requires the ADMIN role.")
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "201",
                description = "Customer created.",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = CustomerResponse::class))],
            ),
            ApiResponse(
                responseCode = "400",
                description = "Validation failed (e.g. blank name, malformed email).",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = VALIDATION_EXAMPLE)])],
            ),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(responseCode = "403", description = "Authenticated but not an ADMIN.", content = [Content()]),
            ApiResponse(
                responseCode = "409",
                description = "Another customer already uses this email.",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = CONFLICT_EXAMPLE)])],
            ),
        ],
    )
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
    @Operation(summary = "Get a customer by id", description = "Returns a single customer. Requires any authenticated role.")
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "The customer.",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = CustomerResponse::class))],
            ),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(
                responseCode = "404",
                description = "No customer with that id.",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = NOT_FOUND_EXAMPLE)])],
            ),
        ],
    )
    suspend fun get(
        @Parameter(description = "Customer id.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable id: UUID,
    ): CustomerResponse = CustomerResponse.from(service.get(id))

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
    @Operation(
        summary = "List & search customers",
        description = "Returns a page of customers. Optionally filter by a free-text term (matched against first name, " +
            "last name, and email), and control paging and sort. Requires any authenticated role.",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "A page of customers."),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
        ],
    )
    suspend fun list(
        @Parameter(description = "Free-text term matched against first name, last name, and email.", example = "jane")
        @RequestParam(required = false) search: String?,
        @Parameter(description = "Zero-based page index (negative values are coerced to 0).", example = "0")
        @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "Page size, coerced into the range 1..100.", example = "20")
        @RequestParam(defaultValue = "20") size: Int,
        @Parameter(
            description = "Sort expression as `field,direction`. Sortable fields: firstName, lastName, email, createdAt.",
            example = "createdAt,desc",
        )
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
    @Operation(summary = "Update a customer", description = "Replaces a customer's details. Requires the ADMIN role.")
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Customer updated.",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = CustomerResponse::class))],
            ),
            ApiResponse(
                responseCode = "400",
                description = "Validation failed.",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = VALIDATION_EXAMPLE)])],
            ),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(responseCode = "403", description = "Authenticated but not an ADMIN.", content = [Content()]),
            ApiResponse(
                responseCode = "404",
                description = "No customer with that id.",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = NOT_FOUND_EXAMPLE)])],
            ),
            ApiResponse(
                responseCode = "409",
                description = "Another customer already uses the new email.",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = CONFLICT_EXAMPLE)])],
            ),
        ],
    )
    suspend fun update(
        @Parameter(description = "Customer id.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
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
    @Operation(summary = "Delete a customer", description = "Deletes a customer by id. Requires the ADMIN role.")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Customer deleted.", content = [Content()]),
            ApiResponse(responseCode = "401", description = "Missing or invalid bearer token.", content = [Content()]),
            ApiResponse(responseCode = "403", description = "Authenticated but not an ADMIN.", content = [Content()]),
            ApiResponse(
                responseCode = "404",
                description = "No customer with that id.",
                content = [Content(mediaType = "application/problem+json", examples = [ExampleObject(value = NOT_FOUND_EXAMPLE)])],
            ),
        ],
    )
    suspend fun delete(
        @Parameter(description = "Customer id.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable id: UUID,
    ) = service.delete(id)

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
