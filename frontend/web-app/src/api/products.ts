import {apiFetch} from './client'
import type {PageResponse, Product, ProductCategory, ProductRequest} from './types'

// [CONSTANT] Every category, in display order. "as const" makes TypeScript keep the exact strings
//            (not just "string[]"), so each element has the type ProductCategory.
export const PRODUCT_CATEGORIES = [
    'CLI_TOOL',
    'IDE_EXTENSION',
    'LIBRARY',
    'TEMPLATE',
    'API',
    'OTHER',
] as const satisfies readonly ProductCategory[]

// [CONSTANT] Human-friendly names. Record<ProductCategory, string> forces an entry for EVERY category:
//            if the backend adds one and you add it to the type, TypeScript reminds you to add a label.
export const CATEGORY_LABELS: Record<ProductCategory, string> = {
    CLI_TOOL: 'CLI tool',
    IDE_EXTENSION: 'IDE extension',
    LIBRARY: 'Library',
    TEMPLATE: 'Template',
    API: 'API',
    OTHER: 'Other',
}

// [TYPE] What the list function needs.
export type ProductListParams = {
    page: number
    size: number
    sort: string                       // e.g. "price,desc" (Spring's "field,direction" format)
    category: ProductCategory | null   // null = all categories
}

// [FUNCTION] GET /api/products?page=&size=&sort=&category=   (public endpoint)
export function listProducts(params: ProductListParams): Promise<PageResponse<Product>> {
    const query = new URLSearchParams({
        page: String(params.page),
        size: String(params.size),
        sort: params.sort,
    })
    // Only send category when one is chosen (the backend treats "missing" as "all").
    if (params.category !== null) {
        query.set('category', params.category)
    }
    // `${query}` turns it into text like "page=0&size=6&sort=createdAt%2Cdesc".
    return apiFetch<PageResponse<Product>>(`/api/products?'${query}`)
}
// GET /api/products/{id}. encodeURIComponent protects the URL if id contains odd characters.
export function getProduct(id: string): Promise<Product>{
    return apiFetch<Product>(`/api/products/${encodeURIComponent(id)}`)
}
// POST /api/products (DEVELOPER or ADMIN). Resolves with the created product (201).
export function createProduct(request: ProductRequest): Promise<Product> {
    return apiFetch<Product>('/api/products', {
        method: 'POST',
        body: JSON.stringify(request),
    })
}