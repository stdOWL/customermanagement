import { api } from './client'
import type { Customer, CustomerRequest, Page } from '../types'

export interface CustomerQuery {
  search?: string
  page: number
  size: number
  sort: string
}

export async function listCustomers(query: CustomerQuery): Promise<Page<Customer>> {
  const { data } = await api.get<Page<Customer>>('/api/customers', {
    params: {
      search: query.search?.trim() ? query.search.trim() : undefined,
      page: query.page,
      size: query.size,
      sort: query.sort,
    },
  })
  return data
}

export async function createCustomer(request: CustomerRequest): Promise<Customer> {
  const { data } = await api.post<Customer>('/api/customers', request)
  return data
}

export async function updateCustomer(id: string, request: CustomerRequest): Promise<Customer> {
  const { data } = await api.put<Customer>(`/api/customers/${id}`, request)
  return data
}

export async function deleteCustomer(id: string): Promise<void> {
  await api.delete(`/api/customers/${id}`)
}
