import { http, HttpResponse } from 'msw'
import { screen } from '@testing-library/react'
// [IMPORT] userEvent: simulates REAL interactions (focus, each keystroke, click), not just one fake event.
import userEvent from '@testing-library/user-event'
import { Route } from 'react-router'
import { describe, expect, it } from 'vitest'
import { makeToken } from '../test/fixtures'
import { renderWithProviders } from '../test/render'
import { server } from '../test/server'
import { LoginPage } from './LoginPage'

// [FUNCTION] The routes these tests need: the login page plus two simple targets to land on.
function loginRoutes() {
    return (
        <>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/" element={<p>Home page</p>} />
            <Route path="/profile" element={<p>Profile page</p>} />
        </>
    )
}

// [FUNCTION] The user's actions, shared by the tests. async: every userEvent call returns a Promise.
async function fillInAndSubmit() {
    const user = userEvent.setup()
    // Find the fields by their LABEL, the way a person (or a screen reader) would.
    await user.type(screen.getByLabelText('Email'), 'neesh@example.com')
    await user.type(screen.getByLabelText('Password'), 'SuperSecret123')
    await user.click(screen.getByRole('button', { name: 'Sign in' }))
}

describe('LoginPage', () => {
    it('shows a friendly message for a wrong password', async () => {
        // Arrange: the fake backend rejects the login, like the real user-service does.
        server.use(
            http.post('/api/auth/login', () =>
                HttpResponse.json({ status: 401, title: 'Unauthorized', detail: 'Invalid email or password' }, { status: 401 }),
            ),
        )
        renderWithProviders(loginRoutes(), { route: '/login' })

        // Act
        await fillInAndSubmit()

        // Assert: findBy WAITS for the message to appear (the request is asynchronous).
        expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password.')
        expect(localStorage.getItem('devflow.token')).toBeNull()
    })

    it('sends the credentials, stores the token and goes to the home page', async () => {
        let sentBody: unknown = null
        server.use(
            // async handler: read the JSON body the page sent.
            http.post('/api/auth/login', async ({ request }) => {
                sentBody = await request.json()
                return HttpResponse.json({ accessToken: makeToken(), tokenType: 'Bearer', expiresIn: 3600 })
            }),
        )
        renderWithProviders(loginRoutes(), { route: '/login' })

        await fillInAndSubmit()

        expect(await screen.findByText('Home page')).toBeInTheDocument()
        expect(localStorage.getItem('devflow.token')).not.toBeNull()
        expect(sentBody).toEqual({ email: 'neesh@example.com', password: 'SuperSecret123' })
    })

    it('returns to the page you came from', async () => {
        server.use(
            http.post('/api/auth/login', () =>
                HttpResponse.json({ accessToken: makeToken(), tokenType: 'Bearer', expiresIn: 3600 }),
            ),
        )
        // Start on /login WITH the navigation state RequireAuth would have attached.
        renderWithProviders(loginRoutes(), { route: { pathname: '/login', state: { from: '/profile' } } })

        await fillInAndSubmit()

        expect(await screen.findByText('Profile page')).toBeInTheDocument()
    })
})