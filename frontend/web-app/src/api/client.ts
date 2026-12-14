// [IMPORT] Type-only import (required by our tsconfig for types).
import type { ProblemDetail } from './types'

// [CONSTANT] The key under which the token is stored in localStorage.
//            Prefixing with the app name avoids clashes with other apps on the same origin.
const TOKEN_KEY = 'devflow.token'

// ---------------------------------------------------------------------------
// Token storage
// ---------------------------------------------------------------------------

// [FUNCTION] Returns the stored token, or null if there is none or it has expired.
export function getToken(): string | null {
    // [CALL] localStorage: a small key -> string store in the browser, per origin, kept across restarts. [BG-STORAGE 2]
    const token = localStorage.getItem(TOKEN_KEY)
    // [IF] An expired token is useless (the gateway would answer 401), so remove it right away.
    if (token !== null && isExpired(token)) {
        localStorage.removeItem(TOKEN_KEY)
        return null
    }
    return token
}

// [FUNCTION] Saves a token after a successful login.
export function setToken(token: string): void {
    localStorage.setItem(TOKEN_KEY, token)
}

// [FUNCTION] Removes the token (logout, or the server rejected it).
export function clearToken(): void {
    localStorage.removeItem(TOKEN_KEY)
}

// [FUNCTION] Reads the "exp" claim of a JWT without verifying the signature.
//   Reading it is fine for UI decisions; only the SERVER's verification decides what is allowed.
//   A JWT is header.payload.signature, and each part is base64url-encoded.
function isExpired(token: string): boolean {
    // [TRY] Anything malformed counts as expired.
    try {
        // [VARIABLE] The middle part is the payload (the claims).
        const payloadPart = token.split('.')[1]
        // [CALL] base64url uses '-' and '_' where base64 uses '+' and '/'; convert, then decode with atob.
        const json = atob(payloadPart.replace(/-/g, '+').replace(/_/g, '/'))
        // [CAST] "as { exp?: number }" tells TypeScript which shape we expect from JSON.parse.
        const payload = JSON.parse(json) as { exp?: number }
        // [RETURN] exp is in SECONDS since 1970; Date.now() is in MILLISECONDS.
        return payload.exp !== undefined && payload.exp * 1000 <= Date.now()
    } catch {
        return true
    }
}

// ---------------------------------------------------------------------------
// "You were logged out" notification
// ---------------------------------------------------------------------------

// [VARIABLE] A single listener the app can register (module-level = shared by everything that imports this file).
let unauthorizedHandler: (() => void) | null = null

// [FUNCTION] App.tsx calls this once to say "tell me when the session ends".
export function setUnauthorizedHandler(handler: (() => void) | null): void {
    unauthorizedHandler = handler
}

// ---------------------------------------------------------------------------
// Errors
// ---------------------------------------------------------------------------

// [CLASS] An Error subclass carrying the HTTP status and the parsed Problem Details (if any).
//   We write the fields out explicitly: our tsconfig ("erasableSyntaxOnly") doesn't allow the
//   shortcut "constructor(readonly status: number)", because that isn't plain JavaScript.
export class ApiError extends Error {
    // [FIELD] readonly = can't be reassigned after construction (like Java's final).
    readonly status: number
    readonly problem: ProblemDetail | null

    // [CONSTRUCTOR]
    constructor(status: number, message: string, problem: ProblemDetail | null) {
        // [CALL] super(...) runs Error's constructor, which stores the message.
        super(message)
        this.name = 'ApiError'
        this.status = status
        this.problem = problem
    }
}

// ---------------------------------------------------------------------------
// The request function
// ---------------------------------------------------------------------------

// [FUNCTION] Calls our API and returns the parsed JSON body as type T.
//   <T> is a GENERIC type parameter, like Java's <T>: the caller says what it expects back,
//   e.g. apiFetch<UserResponse>('/api/users/me').
//   async = this function returns a Promise<T>; inside, we can use await.
//   RequestInit = fetch's options type (method, headers, body...). "= {}" is a default value.
export async function apiFetch<T>(path: string, options: RequestInit = {}): Promise<T> {
    // [VARIABLE] Headers object (starting from whatever the caller passed).
    const headers = new Headers(options.headers)

    // [IF] We send JSON bodies; tell the server so (otherwise Spring answers 415 Unsupported Media Type).
    if (options.body !== undefined && !headers.has('Content-Type')) {
        headers.set('Content-Type', 'application/json')
    }

    // [IF] Logged in? Attach the token, exactly like your request files did.
    const token = getToken()
    if (token !== null) {
        headers.set('Authorization', `Bearer ${token}`)
    }

    // [CALL] The actual request. "...options" copies all the caller's options, then we override headers.
    //        The path is RELATIVE (/api/...), so it goes to the page's own origin, i.e. the Vite proxy. [BG-ASYNC 3]
    //        If the network itself fails, fetch throws a TypeError (no HTTP status at all).
    const response = await fetch(path, { ...options, headers })

    // [IF] response.ok is true for status 200-299.
    if (!response.ok) {
        // [CALL] Try to read the Problem Details body (it may be empty, e.g. a gateway 401).
        const problem = await readProblem(response)

        // [IF] 401 while we HAD a token = the session is over (expired or rejected).
        //      (A 401 during login itself is just "wrong password", so it doesn't trigger this.)
        if (response.status === 401 && token !== null) {
            clearToken()
            unauthorizedHandler?.() // [OPTIONAL CALL] "?.()" = call it only if it's not null
        }

        // [THROW] "??" = use the right side if the left is null/undefined.
        throw new ApiError(
            response.status,
            problem?.detail ?? problem?.title ?? `Request failed with status ${response.status}`,
            problem,
        )
    }

    // [IF] 204 No Content has no body; calling .json() on it would throw.
    if (response.status === 204) {
        return undefined as T
    }

    // [RETURN] Parse the body as JSON. "as T" trusts the caller's type (TypeScript can't check data at runtime).
    return (await response.json()) as T
}

// [FUNCTION] Reads an error body as Problem Details; returns null if it's empty or not JSON.
async function readProblem(response: Response): Promise<ProblemDetail | null> {
    try {
        return (await response.json()) as ProblemDetail
    } catch {
        return null
    }
}

// [FUNCTION] Extracts the per-field messages from a 400 validation error.
//   Returns {} when the error isn't an ApiError or has no "errors" map.
//   Record<string, string> = an object whose keys and values are strings (like Map<String, String>).
export function getFieldErrors(err: unknown): Record<string, string> {
    // [IF] "unknown" forces us to CHECK the type before using it (safer than "any").
    if (err instanceof ApiError && err.problem !== null) {
        // [VARIABLE] The extra property from the backend (typed "unknown" by the index signature).
        const errors = err.problem.errors
        // [IF] typeof null is "object" in JavaScript (a historic quirk), so we check for null separately.
        if (typeof errors === 'object' && errors !== null) {
            return errors as Record<string, string>
        }
    }
    return {}
}