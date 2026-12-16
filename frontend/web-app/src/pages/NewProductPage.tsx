import { useState } from 'react'
import type { FormEvent } from 'react'
// useMutation: change server data. useQueryClient: access the shared cache.
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { ApiError, getFieldErrors } from '../api/client'
import { CATEGORY_LABELS, PRODUCT_CATEGORIES, createProduct } from '../api/products'
import type { ProductCategory } from '../api/types'
import { useAuth } from '../auth/authContext'
import { TextField } from '../components/TextField'

// What the FORM holds: everything as text, because inputs always give you strings.
//        '' for category means "not chosen yet".
type ProductForm = {
    name: string
    description: string
    category: ProductCategory | ''
    price: string
}

type FieldErrors = Partial<Record<keyof ProductForm, string>>

const EMPTY_FORM: ProductForm = { name: '', description: '', category: '', price: '' }

// [COMPONENT]
export function NewProductPage() {
    const { user } = useAuth()
    const navigate = useNavigate()
    // [HOOK] The same QueryClient we created in main.tsx.
    const queryClient = useQueryClient()

    const [form, setForm] = useState<ProductForm>(EMPTY_FORM)
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})

    // [HOOK] Describes the mutation; nothing is sent until we call mutation.mutate(...). [BG-MUTATION 3]
    const mutation = useMutation({
        // [OPTION] The function that performs the change. It receives what we pass to mutate().
        mutationFn: createProduct,
        // [OPTION] Runs after a 2xx. "created" is the Product the backend returned.
        onSuccess: (created) => {
            // [CALL] Every key STARTING with ['products'] (all list pages, all filters) is now stale.
            queryClient.invalidateQueries({ queryKey: ['products'] })
            // [CALL] Seed the detail page's cache entry, so it renders instantly without a request.
            queryClient.setQueryData(['products', 'detail', created.id], created)
            navigate(`/products/${created.id}`)
        },
        // [OPTION] Runs after a failure. Field errors go under the inputs; other errors are shown below.
        onError: (err) => {
            if (err instanceof ApiError && err.status === 400) {
                setFieldErrors(getFieldErrors(err))
            }
        },
    })

    // [FUNCTION] Update one field and clear its error (same pattern as RegisterPage).
    function update(field: keyof ProductForm, value: string) {
        setForm((prev) => ({ ...prev, [field]: value }))
        setFieldErrors((prev) => ({ ...prev, [field]: undefined }))
    }

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setFieldErrors({})
        // [CALL] Convert form text → API types, then start the request.
        //   No await needed here: the mutation's own state (isPending, isError) drives the UI.
        mutation.mutate({
            name: form.name,
            description: form.description,
            category: form.category === '' ? null : form.category,
            price: form.price.trim() === '' ? null : Number(form.price),
        })
    }

    // --- Early returns (after ALL hooks) ---

    if (!user) return <p>Loading...</p>

    if (user.role !== 'DEVELOPER' && user.role !== 'ADMIN') {
        return (
            <section className="panel">
                <h2>Selling is not available</h2>
                <p className="muted">Your account role ({user.role}) can browse and buy, but not sell products.</p>
                <Link to="/products">Back to the marketplace</Link>
            </section>
        )
    }

    // [VARIABLE] A general message for errors that aren't per-field.
    const err = mutation.error
    let generalError: string | null = null
    if (err instanceof ApiError && err.status === 400) generalError = 'Please fix the highlighted fields.'
    else if (err instanceof ApiError && err.status === 403) generalError = 'Your role is not allowed to sell products.'
    else if (err instanceof ApiError && err.status >= 500) generalError = 'The server is not available. Please try again.'
    else if (err) generalError = err.message

    return (
        <section className="panel panel--wide">
            <Link to="/products" className="back-link">
                ← Back to the marketplace
            </Link>
            <h2>Sell a product</h2>

            <form className="form" onSubmit={handleSubmit} noValidate>
                <TextField
                    id="name"
                    label="Name"
                    value={form.name}
                    onChange={(v) => update('name', v)}
                    error={fieldErrors.name}
                />

                {/* A <textarea> for long text. Same "field" structure as TextField, written out by hand. */}
                <label className="field" htmlFor="description">
                    Description
                    <textarea
                        id="description"
                        rows={5}
                        value={form.description}
                        onChange={(e) => update('description', e.target.value)}
                        className={fieldErrors.description ? 'input--invalid' : undefined}
                        aria-invalid={fieldErrors.description ? true : undefined}
                    />
                    {fieldErrors.description && <span className="field__error">{fieldErrors.description}</span>}
                </label>

                <label className="field" htmlFor="category">
                    Category
                    <select
                        id="category"
                        value={form.category}
                        onChange={(e) => update('category', e.target.value)}
                        className={fieldErrors.category ? 'input--invalid' : undefined}
                        aria-invalid={fieldErrors.category ? true : undefined}
                    >
                        <option value="">Choose a category</option>
                        {PRODUCT_CATEGORIES.map((c) => (
                            <option key={c} value={c}>
                                {CATEGORY_LABELS[c]}
                            </option>
                        ))}
                    </select>
                    {fieldErrors.category && <span className="field__error">{fieldErrors.category}</span>}
                </label>

                {/* type="number" shows a numeric keyboard on phones; the value still arrives as a string. */}
                <TextField
                    id="price"
                    label="Price (USD)"
                    type="number"
                    value={form.price}
                    onChange={(v) => update('price', v)}
                    error={fieldErrors.price}
                />

                {generalError && (
                    <p className="error" role="alert">
                        {generalError}
                    </p>
                )}

                {/* mutation.isPending = the request is in flight. */}
                <button className="button" type="submit" disabled={mutation.isPending}>
                    {mutation.isPending ? 'Publishing...' : 'Publish product'}
                </button>
            </form>
        </section>
    )
}