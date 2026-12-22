import type { ProblemDetail } from './types'

const TOKEN_KEY = 'devflow.token'

export function getToken(): string | null {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token !== null && isExpired(token)) {
        localStorage.removeItem(TOKEN_KEY)
        return null
    }
    return token
}

export function setToken(token: string): void {
    localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken(): void {
    localStorage.removeItem(TOKEN_KEY)
}

function isExpired(token: string): boolean {
    try {
        const payloadPart = token.split('.')[1]
        const json = atob(payloadPart.replace(/-/g, '+').replace(/_/g, '/'))
        const payload = JSON.parse(json) as { exp?: number }
        return payload.exp !== undefined && payload.exp * 1000 <= Date.now()
    } catch {
        return true
    }
}

let unauthorizedHandler: (() => void) | null = null

export function setUnauthorizedHandler(handler: (() => void) | null): void {
    unauthorizedHandler = handler
}

// ---------------------------------------------------------------------------
// Errors
// ---------------------------------------------------------------------------

// [CLASS] Now also carries the response HEADERS (null for errors without a response).
export class ApiError extends Error {
    readonly status: number
    readonly problem: ProblemDetail | null
    readonly headers: Headers | null

    // [CONSTRUCTOR] "headers = null" is a DEFAULT VALUE, so older 3-argument calls would still work.
    constructor(status: number, message: string, problem: ProblemDetail | null, headers: Headers | null = null) {
        super(message)
        this.name = 'ApiError'
        this.status = status
        this.problem = problem
        this.headers = headers
    }

    // [GETTER] Read like a field (err.retryAfterSeconds), but computed when read.
    //   Retry-After: the number of seconds the server asks us to wait (sent with 429 and 503).
    get retryAfterSeconds(): number | null {
        const value = this.headers?.get('Retry-After')
        if (value === null || value === undefined) return null
        const seconds = Number(value)
        return Number.isFinite(seconds) ? seconds : null
    }
}

// ---------------------------------------------------------------------------
// Rate-limit headers
// ---------------------------------------------------------------------------

// [TYPE] The AI service's per-user hourly budget, as reported in its response headers.
export type RateLimitInfo = {
    limit: number
    remaining: number
}

// [FUNCTION] Reads X-RateLimit-Limit / X-RateLimit-Remaining (header names are case-insensitive).
//   Returns null when they're absent (most endpoints don't send them).
export function readRateLimit(headers: Headers | null): RateLimitInfo | null {
    if (headers === null) return null
    const limitText = headers.get('X-RateLimit-Limit')
    const remainingText = headers.get('X-RateLimit-Remaining')
    if (limitText === null || remainingText === null) return null
    const limit = Number(limitText)
    const remaining = Number(remainingText)
    if (!Number.isFinite(limit) || !Number.isFinite(remaining)) return null
    return { limit, remaining: Math.max(0, remaining) }
}

// ---------------------------------------------------------------------------
// The request functions
// ---------------------------------------------------------------------------

// [FUNCTION] Like apiFetch, but also returns the response headers.
export async function apiFetchWithHeaders<T>(
    path: string,
    options: RequestInit = {},
): Promise<{ data: T; headers: Headers }> {
    const headers = new Headers(options.headers)

    if (options.body !== undefined && !headers.has('Content-Type')) {
        headers.set('Content-Type', 'application/json')
    }

    const token = getToken()
    if (token !== null) {
        headers.set('Authorization', `Bearer ${token}`)
    }

    const url = new URL(path, window.location.origin)
    const response = await fetch(url, { ...options, headers })

    if (!response.ok) {
        const problem = await readProblem(response)

        if (response.status === 401 && token !== null) {
            clearToken()
            unauthorizedHandler?.()
        }

        // [THROW] NEW: pass the headers along (Retry-After, X-RateLimit-*).
        throw new ApiError(
            response.status,
            problem?.detail ?? problem?.title ?? `Request failed with status ${response.status}`,
            problem,
            response.headers,
        )
    }

    if (response.status === 204) {
        return { data: undefined as T, headers: response.headers }
    }

    return { data: (await response.json()) as T, headers: response.headers }
}

// [FUNCTION] The original API: just the body. All existing callers keep using this.
export async function apiFetch<T>(path: string, options: RequestInit = {}): Promise<T> {
    const { data } = await apiFetchWithHeaders<T>(path, options)
    return data
}

async function readProblem(response: Response): Promise<ProblemDetail | null> {
    try {
        return (await response.json()) as ProblemDetail
    } catch {
        return null
    }
}

// [FUNCTION] (unchanged) Per-field messages from a 400 validation error.
export function getFieldErrors(err: unknown): Record<string, string> {
    if (err instanceof ApiError && err.problem !== null) {
        const errors = err.problem.errors
        if (typeof errors === 'object' && errors !== null) {
            return errors as Record<string, string>
        }
    }
    return {}
}