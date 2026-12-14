// [IMPORT] Our client functions and the types.
import { apiFetch, clearToken, setToken } from './client'
import type { LoginRequest, LoginResponse, RegisterRequest, UserResponse } from './types'

// [FUNCTION] Logs in and stores the token. Throws ApiError on failure (e.g. 401 wrong password).
export async function login(request: LoginRequest): Promise<void> {
    // [CALL] POST with a JSON body. JSON.stringify turns the object into the text '{"email":"...","password":"..."}'.
    const response = await apiFetch<LoginResponse>('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify(request),
    })
    // [CALL] Only reached on success: keep the token for later requests.
    setToken(response.accessToken)
}

// [FUNCTION] Creates an account. Resolves with the new user (201), or throws ApiError (400 validation, 409 duplicate).
//   Public endpoint: the gateway's SecurityConfig has POST /api/users/register as permitAll.
export function register(request: RegisterRequest): Promise<UserResponse> {
    return apiFetch<UserResponse>('/api/users/register', {
        method: 'POST',
        body: JSON.stringify(request),
    })
}

// [FUNCTION] The logged-in user's profile. apiFetch adds the Authorization header itself.
export function getMe(): Promise<UserResponse> {
    return apiFetch<UserResponse>('/api/users/me')
}

// [FUNCTION] Logging out with JWTs is purely client-side: forget the token.
//   (The token itself stays valid until it expires. Revoking tokens early would need a server-side
//    denylist, which is a topic for the hardening phase.)
export function logout(): void {
    clearToken()
}