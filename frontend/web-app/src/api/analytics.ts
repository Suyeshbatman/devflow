import { apiFetch } from './client'

// [TYPE] Mirrors SellerStatsResponse.java. lastSoldAt is null when there has never been a sale.
export type SellerStats = {
    sellerId: string
    unitsSold: number
    revenue: number
    orderCount: number
    lastSoldAt: string | null
}

// [TYPE] Mirrors ProductStatsResponse.java. productName is the name at the time of the most recent sale.
export type ProductStats = {
    productId: string
    productName: string
    sellerId: string
    unitsSold: number
    revenue: number
    orderCount: number
    lastSoldAt: string
}

// [FUNCTION] GET /api/analytics/sellers/me → your totals (all zeros if you've sold nothing).
export function getMySellerStats(): Promise<SellerStats> {
    return apiFetch<SellerStats>('/api/analytics/sellers/me')
}

// [FUNCTION] GET /api/analytics/sellers/me/products → your products, highest revenue first (NEW in 6.8).
export function getMyProductStats(): Promise<ProductStats[]> {
    return apiFetch<ProductStats[]>('/api/analytics/sellers/me/products')
}

// [FUNCTION] GET /api/analytics/products/top?limit= → ADMIN only (403 for others).
export function getTopProducts(limit: number): Promise<ProductStats[]> {
    return apiFetch<ProductStats[]>(`/api/analytics/products/top?limit=${limit}`)
}