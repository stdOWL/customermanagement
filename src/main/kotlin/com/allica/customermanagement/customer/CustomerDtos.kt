package com.allica.customermanagement.customer

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime
import java.util.UUID

/**
 * Inbound request payload carrying the validated details used to create or update a customer.
 */
@Schema(description = "Customer details to create or update.")
data class CustomerRequest(
    @field:Schema(description = "Given name.", example = "Jane")
    @field:NotBlank
    @field:Size(max = 100)
    val firstName: String,
    @field:Schema(description = "Family name.", example = "Doe")
    @field:NotBlank
    @field:Size(max = 100)
    val lastName: String,
    @field:Schema(
        description = "Email address. Must be well-formed with a real domain and TLD; lenient values like \"test@t\" are rejected.",
        example = "jane.doe@example.com",
    )
    @field:NotBlank
    @field:Email(
        // The default @Email check accepts addresses with no real domain (e.g. "a@b");
        // require a dotted domain with a TLD so "test@t" is rejected.
        regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
        message = "must be a well-formed email address",
    )
    @field:Size(max = 255)
    val email: String,
    @field:Schema(description = "Optional contact phone number.", example = "+44 20 7946 0000", nullable = true)
    @field:Size(max = 30)
    val phone: String? = null,
)

/**
 * Outbound response payload exposing a customer's public fields, including audit metadata.
 */
@Schema(description = "A customer record with audit metadata.")
data class CustomerResponse(
    @field:Schema(description = "Unique identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    val id: UUID,
    @field:Schema(description = "Given name.", example = "Jane")
    val firstName: String,
    @field:Schema(description = "Family name.", example = "Doe")
    val lastName: String,
    @field:Schema(description = "Email address.", example = "jane.doe@example.com")
    val email: String,
    @field:Schema(description = "Contact phone number, if provided.", example = "+44 20 7946 0000", nullable = true)
    val phone: String?,
    @field:Schema(description = "Username that created the record.", example = "admin", nullable = true)
    val createdBy: String?,
    @field:Schema(description = "Username that last modified the record.", example = "admin", nullable = true)
    val lastModifiedBy: String?,
    @field:Schema(description = "Creation timestamp.", example = "2026-06-19T04:21:14.566", nullable = true)
    val createdAt: LocalDateTime?,
    @field:Schema(description = "Last-update timestamp.", example = "2026-06-19T04:21:14.566", nullable = true)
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
@Schema(description = "A single page of results.")
data class PageResponse<T>(
    @field:Schema(description = "Items on the current page.")
    val content: List<T>,
    @field:Schema(description = "Zero-based index of the current page.", example = "0")
    val page: Int,
    @field:Schema(description = "Requested page size.", example = "20")
    val size: Int,
    @field:Schema(description = "Total number of matching elements across all pages.", example = "42")
    val totalElements: Long,
    @field:Schema(description = "Total number of pages available.", example = "3")
    val totalPages: Int,
)
