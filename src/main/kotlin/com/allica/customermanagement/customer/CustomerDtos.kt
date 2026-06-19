package com.allica.customermanagement.customer

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime
import java.util.UUID

/**
 * Inbound request payload carrying the validated details used to create or update a customer.
 */
data class CustomerRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val firstName: String,
    @field:NotBlank
    @field:Size(max = 100)
    val lastName: String,
    @field:NotBlank
    @field:Email(
        // The default @Email check accepts addresses with no real domain (e.g. "a@b");
        // require a dotted domain with a TLD so "test@t" is rejected.
        regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
        message = "must be a well-formed email address",
    )
    @field:Size(max = 255)
    val email: String,
    @field:Size(max = 30)
    val phone: String? = null,
)

/**
 * Outbound response payload exposing a customer's public fields, including audit metadata.
 */
data class CustomerResponse(
    val id: UUID,
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String?,
    val createdBy: String?,
    val lastModifiedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
) {
    companion object {
        /**
         * Maps a [Customer] entity to its [CustomerResponse] representation.
         *
         * @param customer the entity to convert.
         * @return the response payload mirroring the entity.
         */
        fun from(customer: Customer) = CustomerResponse(
            id = customer.id,
            firstName = customer.firstName,
            lastName = customer.lastName,
            email = customer.email,
            phone = customer.phone,
            createdBy = customer.createdBy,
            lastModifiedBy = customer.lastModifiedBy,
            createdAt = customer.createdAt,
            updatedAt = customer.updatedAt,
        )
    }
}

/**
 * Generic paginated response wrapper.
 *
 * @param T the type of the items in the page.
 * @property content the items on the current page.
 * @property page the zero-based index of the current page.
 * @property size the requested page size.
 * @property totalElements the total number of matching elements across all pages.
 * @property totalPages the total number of pages available.
 */
data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)
