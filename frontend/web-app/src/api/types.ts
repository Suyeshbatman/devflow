// [TYPE] Body of POST /api/auth/login. Mirrors LoginRequest.java.
export type LoginRequest = {
    email: string
    password: string
}

// [TYPE] Response of the login endpoint. Mirrors LoginResponse.java: (accessToken, "Bearer", 3600).
export type LoginResponse = {
    accessToken: string
    tokenType: string
    expiresIn: number // seconds
}

// [TYPE] Body of POST /api/users/register. Mirrors RegisterRequest.java (email, password, fullName).
export type RegisterRequest = {
    email: string
    password: string
    fullName: string
}

// [TYPE] Response of GET /api/users/me. Mirrors UserResponse.java (adjust if yours differs).
//        A UUID or an Instant arrives in JSON as a string, so both are typed as string here.
export type UserResponse = {
    id: string
    email: string
    fullName: string
    role: string
    enabled: boolean
    createdAt: string
}

// [TYPE] The error body Spring sends (RFC 9457 "Problem Details", produced by your GlobalExceptionHandler).
//        "?" marks a field as optional (it may be missing).
export type ProblemDetail = {
    type?: string
    title?: string
    status: number
    detail?: string
    instance?: string
    // [INDEX SIGNATURE] "any other keys may also exist" (e.g. your field-errors map for validation).
    [extra: string]: unknown
}

export type ProductCategory = 'CLI_TOOL' | 'IDE_EXTENSION' | 'LIBRARY' | 'TEMPLATE' | 'API' | 'OTHER'

export type Product = {
    id: string
    sellerId: string
    name: string
    description: string
    category: ProductCategory
    price: number
    status: 'ACTIVE' | 'ARCHIVED'
    createdAt: string
    updatedAt: string
}

export type ProductRequest = {
    name: string
    description: string
    category: ProductCategory | null
    price: number | null
}

export type PageResponse<T> ={
    content: T[]
    page: number
    size: number
    totalElements: number
    totalPages: number
    first: boolean
    last: boolean
}

// [TYPE] One line of a placed order. Mirrors OrderItemResponse.java.
//        productName and unitPrice are SNAPSHOTS: what the product was called and cost when bought.
export type OrderItem = {
    productId: string
    productName: string
    sellerId: string
    unitPrice: number
    quantity: number
    lineTotal: number // unitPrice × quantity, calculated by the server
}

// [TYPE] A placed order. Mirrors OrderResponse.java.
export type Order = {
    id: string
    buyerId: string
    status: 'PLACED' | 'CANCELLED'
    totalAmount: number
    createdAt: string
    items: OrderItem[]
}

// [TYPE] Body of POST /api/orders. Mirrors CreateOrderRequest.java: ONLY ids and quantities, never prices.
export type CreateOrderRequest = {
    items: { productId: string; quantity: number }[]
}