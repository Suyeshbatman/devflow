import { http, HttpResponse } from 'msw'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route } from 'react-router'
import { describe, expect, it } from 'vitest'
import { makeProduct, pageOf } from '../test/fixtures'
import { renderWithProviders } from '../test/render'
import { server } from '../test/server'
import { ProductsPage } from './ProductsPage'

// [CONSTANT] Tool 1 ... Tool 8. Even = LIBRARY (4 of them), odd = CLI_TOOL.
const CATALOG = Array.from({ length: 8 }, (_, i) => makeProduct(i + 1))

// [FUNCTION] Installs a fake GET /api/products that behaves like the real one (filter, then paginate)
//   and returns the list of query strings it received, so tests can inspect them.
function mockProductsApi(): URLSearchParams[] {
    const received: URLSearchParams[] = []
    server.use(
        http.get('/api/products', ({ request }) => {
            const params = new URL(request.url).searchParams
            received.push(params)
            const category = params.get('category')
            const matching = category ? CATALOG.filter((p) => p.category === category) : CATALOG
            return HttpResponse.json(pageOf(matching, Number(params.get('page')), Number(params.get('size'))))
        }),
    )
    return received
}

// [FUNCTION] Render the page at /products as a logged-in DEVELOPER (TEST_USER).
function renderProductsPage() {
    renderWithProviders(<Route path="/products" element={<ProductsPage />} />, {
        route: '/products',
        loggedIn: true,
    })
}

describe('ProductsPage', () => {
    it('shows the first page of products', async () => {
        mockProductsApi()
        renderProductsPage()

        expect(await screen.findByText('Page 1 of 2 · 8 products')).toBeInTheDocument()
        // Each card's name is an <h3>: count them.
        expect(screen.getAllByRole('heading', { level: 3 })).toHaveLength(6)
        expect(screen.getByText('Tool 1')).toBeInTheDocument()
        expect(screen.getByText('$11.00')).toBeInTheDocument() // the formatted price of Tool 1
    })

    it('loads the next page when Next is clicked', async () => {
        const received = mockProductsApi()
        renderProductsPage()
        await screen.findByText('Page 1 of 2 · 8 products')

        await userEvent.setup().click(screen.getByRole('button', { name: 'Next' }))

        expect(await screen.findByText('Page 2 of 2 · 8 products')).toBeInTheDocument()
        expect(screen.getByText('Tool 7')).toBeInTheDocument()
        // .at(-1) = the LAST element: the most recent request.
        expect(received.at(-1)?.get('page')).toBe('1')
    })

    it('filters by category and starts again from the first page', async () => {
        const received = mockProductsApi()
        renderProductsPage()
        await screen.findByText('Page 1 of 2 · 8 products')

        // selectOptions picks an <option> by its VALUE (or its visible text).
        await userEvent.setup().selectOptions(screen.getByLabelText('Category'), 'LIBRARY')

        expect(await screen.findByText('Page 1 of 1 · 4 products')).toBeInTheDocument()
        expect(screen.queryByText('Tool 1')).not.toBeInTheDocument() // Tool 1 is a CLI tool
        const last = received.at(-1)
        expect(last?.get('category')).toBe('LIBRARY')
        expect(last?.get('page')).toBe('0')
    })

    it('offers "Sell a product" to developers', async () => {
        mockProductsApi()
        renderProductsPage()
        // The link appears once /api/users/me (the default handler) has loaded the DEVELOPER profile.
        expect(await screen.findByRole('link', { name: 'Sell a product' })).toBeInTheDocument()
    })

    it('shows an error message when the server fails', async () => {
        server.use(http.get('/api/products', () => HttpResponse.json({ status: 500 }, { status: 500 })))
        renderProductsPage()

        // A REGULAR EXPRESSION /.../ matches part of the text (the rest is the error detail).
        expect(await screen.findByText(/Could not load products/)).toBeInTheDocument()
    })
})