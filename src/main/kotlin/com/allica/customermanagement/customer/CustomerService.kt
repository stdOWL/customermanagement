package com.allica.customermanagement.customer

import kotlinx.coroutines.reactor.awaitSingle
import org.springframework.data.domain.Sort
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate
import org.springframework.data.relational.core.query.Criteria
import org.springframework.data.relational.core.query.Query
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime
import java.util.UUID

@Service
class CustomerService(
    private val repository: CustomerRepository,
    private val template: R2dbcEntityTemplate,
) {
    suspend fun create(request: CustomerRequest): Customer {
        if (repository.existsByEmail(request.email)) throw emailConflict()
        val now = LocalDateTime.now()
        return repository.save(
            Customer(
                id = UUID.randomUUID(),
                firstName = request.firstName,
                lastName = request.lastName,
                email = request.email,
                phone = request.phone,
                createdAt = now,
                updatedAt = now,
                version = null,
            ),
        )
    }

    suspend fun get(id: UUID): Customer = repository.findById(id) ?: throw notFound(id)

    suspend fun update(id: UUID, request: CustomerRequest): Customer {
        val existing = repository.findById(id) ?: throw notFound(id)
        if (request.email != existing.email && repository.existsByEmail(request.email)) {
            throw emailConflict()
        }
        return repository.save(
            existing.copy(
                firstName = request.firstName,
                lastName = request.lastName,
                email = request.email,
                phone = request.phone,
                updatedAt = LocalDateTime.now(),
            ),
        )
    }

    suspend fun delete(id: UUID) {
        if (!repository.existsById(id)) throw notFound(id)
        repository.deleteById(id)
    }

    suspend fun search(term: String?, page: Int, size: Int, sort: Sort): PageResponse<CustomerResponse> {
        val criteria = if (term.isNullOrBlank()) {
            Criteria.empty()
        } else {
            Criteria.where("firstName").like("%$term%").ignoreCase(true)
                .or("lastName").like("%$term%").ignoreCase(true)
                .or("email").like("%$term%").ignoreCase(true)
        }
        val query = Query.query(criteria)
        val total = template.count(query, Customer::class.java).awaitSingle()
        val content = template.select(Customer::class.java)
            .matching(query.sort(sort).limit(size).offset(page.toLong() * size))
            .all()
            .collectList()
            .awaitSingle()
            .map(CustomerResponse::from)
        val totalPages = if (size == 0) 0 else ((total + size - 1) / size).toInt()
        return PageResponse(content, page, size, total, totalPages)
    }

    private fun notFound(id: UUID) =
        ResponseStatusException(HttpStatus.NOT_FOUND, "Customer $id not found")

    private fun emailConflict() =
        ResponseStatusException(HttpStatus.CONFLICT, "A customer with that email already exists")
}
