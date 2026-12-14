// [IMPORT] createContext makes a context object; useContext reads the nearest Provider's value.
import { createContext, useContext } from 'react'
import type { RegisterRequest, UserResponse } from '../api/types'

// [TYPE] Everything the rest of the app can get from useAuth().
export type AuthContextValue = {
    loggedIn: boolean                                          // [FIELD] a valid token exists
    user: UserResponse | null                                  // [FIELD] the profile, once loaded
    profileError: string | null                                // [FIELD] set if /me failed (not 401)
    login: (email: string, password: string) => Promise<void> // [METHOD] throws ApiError on failure
    register: (request: RegisterRequest) => Promise<void>      // [METHOD] creates the account, then logs in
    logout: () => void                                         // [METHOD]
}

// [CONSTANT] The context object. Its default value (null) is used only when there is NO Provider above,
//            which we treat as a programming mistake (see useAuth).
export const AuthContext = createContext<AuthContextValue | null>(null)

// [HOOK] A custom hook: a normal function whose name starts with "use" and that calls other hooks.
//        The "use" prefix lets React's lint rules check that it's called correctly.
export function useAuth(): AuthContextValue {
    // [CALL] Finds the nearest AuthContext Provider ABOVE the calling component, and subscribes to it. [BG-CONTEXT 2]
    const value = useContext(AuthContext)
    // [IF] Fail fast with a helpful message.
    if (value === null) {
        throw new Error('useAuth() must be used inside <AuthProvider>')
    }
    return value
}