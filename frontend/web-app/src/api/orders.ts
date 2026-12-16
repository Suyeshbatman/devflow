import { apiFetch } from './client'
import type { CreateOrderRequest, Order, PageResponse } from './types'

// [FUNCTION] POST /api/orders → 201 + the created Order.
//   Errors: 400 "Invalid order" (unavailable product, own product, duplicate line) or 400 validation.
export function placeOrder(request: CreateOrderRequest): Promise<Order> {
    return apiFetch<Order>('/api/orders', {
        method: 'POST',
        body: JSON.stringify(request),
    })
}

// [FUNCTION] GET /api/orders?page=&size= → the CALLER's orders, newest first (the buyer comes from the token).
export function listMyOrders(page: number, size: number): Promise<PageResponse<Order>> {
    const query = new URLSearchParams({ page: String(page), size: String(size) })
    return apiFetch<PageResponse<Order>>(`/api/orders?${query}`)
}

// [FUNCTION] GET /api/orders/{id} → 200, or 404 if it doesn't exist OR isn't yours.
export function getOrder(id: string): Promise<Order> {
    return apiFetch<Order>(`/api/orders/${encodeURIComponent(id)}`)
}