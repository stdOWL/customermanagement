package com.allica.customermanagement.customer

import kotlinx.coroutines.reactor.awaitSingle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Sort
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate
import org.springframework.data.relational.core.query.Criteria
import org.springframework.data.relational.core.query.Query
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

/**
 * Application service holding the business logic for managing customers.
 */
@Service
class CustomerService(
    private val repository: CustomerRepository,
    private val template: R2dbcEntityTemplate,
) {
    /**
     * Creates a new customer after ensuring the email is not already in use.
     *
     * @param request the customer details to create.
     * @return the persisted customer.
     * @throws ResponseStatusException 409 Conflict if a customer with the same email already exists.
     */
    // created_by / created_at / last_modified_by / updated_at are filled by R2DBC auditing.
    suspend fun create(request: CustomerRequest): Customer {
        if (repository.existsByEmail(request.email)) throw emailConflict()
        return saveOrConflict(
            Customer(
                id = UUID.randomUUID(),
                firstName = request.firstName,
                lastName = request.lastName,
                email = request.email,
                phone = request.phone,
            ),
        )
    }

    /**
     * Retrieves a customer by id.
     *
     * @param id the customer identifier.
     * @return the matching customer.
     * @throws ResponseStatusException 404 Not Found if no customer has the given id.
     */
    suspend fun get(id: UUID): Customer = repository.findById(id) ?: throw notFound(id)

    /**
     * Updates an existing customer, rejecting a change to an email already held by another customer.
     *
     * @param id the identifier of the customer to update.
     * @param request the replacement customer details.
     * @return the updated customer.
     * @throws ResponseStatusException 404 Not Found if no customer has the given id.
     * @throws ResponseStatusException 409 Conflict if the new email is already used by another customer.
     */
    suspend fun update(id: UUID, request: CustomerRequest): Customer {
        val existing = repository.findById(id) ?: throw notFound(id)
        if (request.email != existing.email && repository.existsByEmail(request.email)) {
            throw emailConflict()
        }
        // The audit_log row for this update is written by the DB trigger on customers.
        return saveOrConflict(
            existing.copy(
                firstName = request.firstName,
                lastName = request.lastName,
                email = request.email,
                phone = request.phone,
            ),
        )
    }

    /**
     * Deletes a customer by id.
     *
     * @param id the identifier of the customer to delete.
     * @throws ResponseStatusException 404 Not Found if no customer has the given id.
     */
    suspend fun delete(id: UUID) {
        if (!repository.existsById(id)) throw notFound(id)
        // The audit_log row for this delete is written by the DB trigger on customers.
        repository.deleteById(id)
    }

    /**
     * Searches customers with optional filtering, paging, and sorting.
     *
     * @param term optional case-insensitive term matched against first name, last name, and email; a blank term returns all customers.
     * @param page zero-based page index.
     * @param size number of records per page.
     * @param sort the sort order to apply.
     * @return a page of matching customers including total element and page counts.
     */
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

    // Pre-checks cover the common case; this also turns the unique-constraint race into a 409.
    private suspend fun saveOrConflict(customer: Customer): Customer =
        try {
            repository.save(customer)
        } catch (ex: DataIntegrityViolationException) {
            throw emailConflict()
        }

    private fun notFound(id: UUID) =
        ResponseStatusException(HttpStatus.NOT_FOUND, "Customer $id not found")

    private fun emailConflict() =
        ResponseStatusException(HttpStatus.CONFLICT, "A customer with that email already exists")
}
