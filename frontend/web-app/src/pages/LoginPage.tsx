import { useState } from 'react'
import type { FormEvent } from 'react'
// [IMPORT] Link: navigation without a page reload. useNavigate: navigate from code (after a submit).
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { useAuth } from '../auth/authContext'
import { TextField } from '../components/TextField'

// [COMPONENT] No props anymore: everything comes from the context and the router.
export function LoginPage() {
    const { loggedIn, login } = useAuth()
    const navigate = useNavigate()
    const location = useLocation()

    // [HOOK] All hooks must run BEFORE any early return: React identifies hooks by their call ORDER,
    //        so the same hooks must be called on every render.
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [error, setError] = useState<string | null>(null)
    const [submitting, setSubmitting] = useState(false)

    // [VARIABLE] Where to go after login: the "from" that RequireAuth stored, or "/".
    //   location.state is "unknown" to TypeScript, so we describe the shape we expect.
    const from = (location.state as { from?: string } | null)?.from ?? '/'

    // [IF] Already logged in (e.g. you typed /login in the address bar): leave.
    if (loggedIn) {
        return <Navigate to={from} replace />
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setError(null)
        setSubmitting(true)
        try {
            await login(email, password)
            // [NAVIGATE] Go back to the page that needed a login. replace = /login won't remain in history.
            navigate(from, { replace: true })
        } catch (err) {
            if (err instanceof ApiError && err.status === 401) {
                setError('Wrong email or password.')
            } else if (err instanceof ApiError && err.status >= 500) {
                setError('The server is not available. Is the backend running (scripts\\start-all.ps1)?')
            } else if (err instanceof ApiError) {
                setError(err.message)
            } else {
                setError('Could not reach the server. Check your connection.')
            }
            // [NOTE] setSubmitting(false) only on failure: on success, this page disappears.
            setSubmitting(false)
        }
    }

    return (
        <main className="login">
            <form className="login__form" onSubmit={handleSubmit}>
                <h1>DevFlow</h1>
                <p className="login__subtitle">Sign in to continue</p>

                <TextField id="email" label="Email" type="email" autoComplete="username" value={email} onChange={setEmail} />
                <TextField
                    id="password"
                    label="Password"
                    type="password"
                    autoComplete="current-password"
                    value={password}
                    onChange={setPassword}
                />

                {error && (
                    <p className="error" role="alert">
                        {error}
                    </p>
                )}

                <button className="button" type="submit" disabled={submitting}>
                    {submitting ? 'Signing in...' : 'Sign in'}
                </button>

                {/* [LINK] Renders a normal <a href="/register">, but intercepts the click to navigate without reloading. [BG-ROUTER 1] */}
                <p className="login__alt">
                    No account yet? <Link to="/register">Create one</Link>
                </p>
            </form>
        </main>
    )
}