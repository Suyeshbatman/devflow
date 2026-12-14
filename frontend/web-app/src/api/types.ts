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

// [TYPE] Response of GET /api/users/me. Mirrors UserResponse.java (adjust if yours differs).
//        A UUID or an Instant arrives in JSON as a string, so both are typed as string here.
export type UserResponse = {
    id: string
    email: string
    fullName: string
    role: string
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