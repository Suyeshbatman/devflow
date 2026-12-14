// [IMPORT] useState hook.
import { useState } from 'react'
// [IMPORT] FormEvent is a type only, so we use "import type".
import type { FormEvent } from 'react'
import { login } from '../api/auth'
import { ApiError } from '../api/client'

// [TYPE] Props: the parent gives us a function to call after a successful login.
type LoginPageProps = {
    onLoggedIn: () => void
}

// [COMPONENT]
export function LoginPage({ onLoggedIn }: LoginPageProps) {
    // [HOOK] One piece of state per thing the screen depends on.
    const [email, setEmail] = useState('')            // what's typed in the email box
    const [password, setPassword] = useState('')      // what's typed in the password box
    const [error, setError] = useState<string | null>(null) // message to show, or null
    const [submitting, setSubmitting] = useState(false)     // true while the request is in flight

    // [FUNCTION] Runs when the form is submitted (button click OR Enter key).
    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        // [CALL] Stop the browser's default form behavior (a full page reload). We handle it with JS instead.
        event.preventDefault()
        setError(null)
        setSubmitting(true)

        // [TRY] await can throw: ApiError for HTTP errors, TypeError for network failures.
        try {
            await login({ email, password })
            // [CALL] Success: tell App, which will switch to the logged-in screen.
            onLoggedIn()
        } catch (err) {
            // [IF] instanceof checks which kind of error we caught (like Java).
            if (err instanceof ApiError && err.status === 401) {
                setError('Wrong email or password.')
            } else if (err instanceof ApiError && err.status >= 500) {
                // The Vite proxy answers 5xx when the gateway is down.
                setError('The server is not available. Is the backend running (scripts\\start-all.ps1)?')
            } else if (err instanceof ApiError) {
                // 400 etc.: show the server's own message (Problem Details "detail").
                setError(err.message)
            } else {
                setError('Could not reach the server. Check your connection.')
            }
        } finally {
            // [FINALLY] Runs on success AND failure: re-enable the button.
            setSubmitting(false)
        }
    }

    return (
        <main className="login">
            {/* [JSX] onSubmit receives our async function. */}
            <form className="login__form" onSubmit={handleSubmit}>
                <h1>DevFlow</h1>
                <p className="login__subtitle">Sign in to continue</p>

                {/* [JSX] htmlFor = HTML's "for" attribute: clicking the label focuses the input with that id. */}
                <label className="field" htmlFor="email">
                    Email
                    {/* [CONTROLLED INPUT] value comes FROM state; onChange writes the new text BACK into state.
              e.target.value = the input's current text.
              type="email" also gives basic browser validation and the right mobile keyboard.
              autoComplete helps password managers fill the form. */}
                    <input
                        id="email"
                        type="email"
                        autoComplete="username"
                        required
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                    />
                </label>

                <label className="field" htmlFor="password">
                    Password
                    <input
                        id="password"
                        type="password"
                        autoComplete="current-password"
                        required
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                    />
                </label>

                {/* [CONDITIONAL] "cond && <x/>" renders <x/> only when cond is truthy.
            role="alert" makes screen readers announce the message. */}
                {error && (
                    <p className="error" role="alert">
                        {error}
                    </p>
                )}

                {/* [JSX] disabled while submitting: prevents double submits. */}
                <button className="button" type="submit" disabled={submitting}>
                    {submitting ? 'Signing in...' : 'Sign in'}
                </button>
            </form>
        </main>
    )
}