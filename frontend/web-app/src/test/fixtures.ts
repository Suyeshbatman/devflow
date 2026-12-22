import type { PageResponse, Product, UserResponse } from '../api/types'

// [CONSTANT] The user the fake /api/users/me returns. DEVELOPER = allowed to sell.
export const TEST_USER: UserResponse = {
    id: '11111111-1111-1111-1111-111111111111',
    email: 'neesh@example.com',
    fullName: 'Neesh Dev',
    role: 'DEVELOPER',
    enabled: true,
    createdAt: '2026-11-06T10:00:00Z',
}

// [FUNCTION] A fake JWT that our client code will accept. Only the payload matters to the frontend
//   (it reads "exp"); the signature is never checked in the browser, so "signature" is enough here.
//   Negative expiresInSeconds = an already-expired token.
export function makeToken(expiresInSeconds = 3600): string {
    // btoa: the browser's base64 encoder (also available in Node).
    const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }))
    const payload = btoa(
        JSON.stringify({ sub: TEST_USER.id, exp: Math.floor(Date.now() / 1000) + expiresInSeconds }),
    )
    return `${header}.${payload}.signature`
}

// [FUNCTION] A product with predictable values: makeProduct(3) → "Tool 3", $13.00.
//   Even numbers are LIBRARY, odd numbers CLI_TOOL, so category filters are easy to check.
export function makeProduct(n: number): Product {
    return {
        id: `00000000-0000-0000-0000-${String(n).padStart(12, '0')}`,
        sellerId: '22222222-2222-2222-2222-222222222222',
        name: `Tool ${n}`,
        description: `Description of tool ${n}`,
        category: n % 2 === 0 ? 'LIBRARY' : 'CLI_TOOL',
        price: 10 + n,
        status: 'ACTIVE',
        createdAt: '2026-12-01T10:00:00Z',
        updatedAt: '2026-12-01T10:00:00Z',
    }
}

// [FUNCTION] A GENERIC function: slices any list into one page, the same way Spring's Page works.
export function pageOf<T>(all: T[], page: number, size: number): PageResponse<T> {
    const start = page * size
    const totalPages = Math.max(1, Math.ceil(all.length / size))
    return {
        content: all.slice(start, start + size),
        page,
        size,
        totalElements: all.length,
        totalPages,
        first: page === 0,
        last: page >= totalPages - 1,
    }
}