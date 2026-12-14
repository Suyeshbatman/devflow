import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router'
import { ApiError, getFieldErrors } from '../api/client'
import { useAuth } from '../auth/authContext'
import { TextField } from '../components/TextField'

// [TYPE] The form's state as one object.
type RegisterForm = {
    fullName: string
    email: string
    password: string
    confirmPassword: string
}

// [TYPE] keyof RegisterForm = the union "fullName" | "email" | "password" | "confirmPassword".
//        Partial<Record<K, V>> = an object that MAY have any of those keys, each holding a string.
type FieldErrors = Partial<Record<keyof RegisterForm, string>>

// [CONSTANT] The empty form.
const EMPTY_FORM: RegisterForm = { fullName: '', email: '', password: '', confirmPassword: '' }

// [COMPONENT]
export function RegisterPage() {
    const { loggedIn, register } = useAuth()
    const navigate = useNavigate()

    const [form, setForm] = useState<RegisterForm>(EMPTY_FORM)
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
    const [error, setError] = useState<string | null>(null)
    const [submitting, setSubmitting] = useState(false)

    if (loggedIn) {
        return <Navigate to="/" replace />
    }

    // [FUNCTION] Updates ONE field and clears that field's error.
    //   { ...prev, [field]: value } = copy the old object, then overwrite one key.
    //   [field] in brackets is a "computed property name": the key is the VALUE of the variable.
    //   We create a NEW object instead of modifying the old one: React notices changes by
    //   comparing object identity, so mutating the old object would not re-render.
    function update(field: keyof RegisterForm, value: string) {
        setForm((prev) => ({ ...prev, [field]: value }))
        setFieldErrors((prev) => ({ ...prev, [field]: undefined }))
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setError(null)
        setFieldErrors({})

        // [IF] Client-only rule: the server never receives confirmPassword.
        if (form.password !== form.confirmPassword) {
            setFieldErrors({ confirmPassword: 'Passwords do not match.' })
            return
        }

        setSubmitting(true)
        try {
            // [CALL] Send only the three fields the API expects.
            await register({ fullName: form.fullName, email: form.email, password: form.password })
            navigate('/', { replace: true })
        } catch (err) {
            if (err instanceof ApiError && err.status === 400) {
                // [CALL] The backend's "errors" map → messages under each input.
                //        Its keys (email, password, fullName) match our field names on purpose.
                setFieldErrors(getFieldErrors(err))
                setError('Please fix the highlighted fields.')
            } else if (err instanceof ApiError && err.status === 409) {
                setFieldErrors({ email: 'An account with this email already exists.' })
            } else if (err instanceof ApiError && err.status >= 500) {
                setError('The server is not available. Is the backend running (scripts\\start-all.ps1)?')
            } else if (err instanceof ApiError) {
                setError(err.message)
            } else {
                setError('Could not reach the server. Check your connection.')
            }
            setSubmitting(false)
        }
    }

    return (
        <main className="login">
            {/* [ATTRIBUTE] noValidate: skip the browser's built-in validation popups (see above). */}
            <form className="login__form" onSubmit={handleSubmit} noValidate>
                <h1>Create your account</h1>
                <p className="login__subtitle">Join DevFlow as a developer</p>

                {/* [LAMBDA] onChange={(v) => update('fullName', v)} adapts TextField's (value) callback
            to our (field, value) update function. */}
                <TextField
                    id="fullName"
                    label="Full name"
                    autoComplete="name"
                    value={form.fullName}
                    onChange={(v) => update('fullName', v)}
                    error={fieldErrors.fullName}
                />
                <TextField
                    id="email"
                    label="Email"
                    type="email"
                    autoComplete="email"
                    value={form.email}
                    onChange={(v) => update('email', v)}
                    error={fieldErrors.email}
                />
                <TextField
                    id="password"
                    label="Password (8 to 72 characters)"
                    type="password"
                    autoComplete="new-password"
                    value={form.password}
                    onChange={(v) => update('password', v)}
                    error={fieldErrors.password}
                />
                <TextField
                    id="confirmPassword"
                    label="Confirm password"
                    type="password"
                    autoComplete="new-password"
                    value={form.confirmPassword}
                    onChange={(v) => update('confirmPassword', v)}
                    error={fieldErrors.confirmPassword}
                />

                {error && (
                    <p className="error" role="alert">
                        {error}
                    </p>
                )}

                <button className="button" type="submit" disabled={submitting}>
                    {submitting ? 'Creating account...' : 'Create account'}
                </button>

                <p className="login__alt">
                    Already have an account? <Link to="/login">Sign in</Link>
                </p>
            </form>
        </main>
    )
}