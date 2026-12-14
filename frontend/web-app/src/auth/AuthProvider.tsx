import { useEffect, useState } from 'react'
// [IMPORT] ReactNode = "anything React can render" (elements, text, null...). Type only.
import type { ReactNode } from 'react'
// [IMPORT] "* as authApi" imports EVERY export of auth.ts under one name: authApi.login(...), etc.
//          This avoids a name clash with the login/register/logout functions we define below.
import * as authApi from '../api/auth'
import { ApiError, getToken, setUnauthorizedHandler } from '../api/client'
import type { RegisterRequest, UserResponse } from '../api/types'
import { AuthContext } from './authContext'
import type { AuthContextValue } from './authContext'

// [TYPE] Props: "children" is whatever JSX is written between <AuthProvider> and </AuthProvider>.
type AuthProviderProps = {
    children: ReactNode
}

// [COMPONENT]
export function AuthProvider({ children }: AuthProviderProps) {
    // [HOOK] Lazy initial state (the function runs only on the first render): logged in if a non-expired token exists.
    const [loggedIn, setLoggedIn] = useState(() => getToken() !== null)
    const [user, setUser] = useState<UserResponse | null>(null)
    const [profileError, setProfileError] = useState<string | null>(null)

    // [EFFECT] Once: any 401 with a token (handled in client.ts) resets us to logged out.
    useEffect(() => {
        setUnauthorizedHandler(() => {
            setLoggedIn(false)
            setUser(null)
        })
        // [CLEANUP]
        return () => setUnauthorizedHandler(null)
    }, [])

    // [EFFECT] Whenever we BECOME logged in (on startup with a token, or after login), load the profile.
    useEffect(() => {
        if (!loggedIn) return
        let cancelled = false

        authApi
            .getMe()
            .then((me) => {
                if (!cancelled) {
                    setUser(me)
                    setProfileError(null)
                }
            })
            .catch((err: unknown) => {
                // [IF] instanceof ApiError is the clean way to check the error kind
                //      (simpler than the name/status check we used in 6.2).
                //      401 is already handled by the client; report anything else.
                if (!cancelled && !(err instanceof ApiError && err.status === 401)) {
                    setProfileError('Could not load your profile.')
                }
            })

        return () => {
            cancelled = true
        }
    }, [loggedIn])

    // [FUNCTION] Log in: store the token (inside authApi.login), then flip the flag.
    //            The effect above notices loggedIn changed, and loads the profile.
    //            Errors are NOT caught here: they propagate to the page, which knows how to show them.
    async function login(email: string, password: string): Promise<void> {
        await authApi.login({ email, password })
        setLoggedIn(true)
    }

    // [FUNCTION] Register, then log straight in with the same credentials (one less step for the user).
    async function register(request: RegisterRequest): Promise<void> {
        await authApi.register(request)
        await login(request.email, request.password)
    }

    // [FUNCTION] Forget the token and reset all auth state.
    function logout(): void {
        authApi.logout()
        setUser(null)
        setProfileError(null)
        setLoggedIn(false)
    }

    // [VARIABLE] The object every useAuth() caller receives.
    //   A new object is created on every render of AuthProvider, which re-renders all consumers.
    //   That's fine at our size; large apps wrap it in useMemo to avoid needless re-renders.
    const value: AuthContextValue = { loggedIn, user, profileError, login, register, logout }

    // [JSX] In React 19 the context object itself is the provider: <AuthContext value={...}>.
    //       (Older code writes <AuthContext.Provider value={...}>, which does the same thing.)
    return <AuthContext value={value}>{children}</AuthContext>
}