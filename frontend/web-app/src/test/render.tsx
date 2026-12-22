import type { ReactNode } from 'react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
// [IMPORT] MemoryRouter: a router that keeps the URL in MEMORY (there's no address bar in tests).
import { MemoryRouter, Routes } from 'react-router'
import { setToken } from '../api/client'
import { AuthProvider } from '../auth/AuthProvider'
import { makeToken } from './fixtures'

// [TYPE] The starting URL: a path, or a path plus navigation state (like RequireAuth's { from }).
type StartingRoute = string | { pathname: string; state?: unknown }

type RenderOptions = {
    route?: StartingRoute
    loggedIn?: boolean
}

// [FUNCTION] Render some <Route> elements inside all the app's providers.
//   Returns what RTL's render returns (rarely needed: tests use "screen" instead).
export function renderWithProviders(routes: ReactNode, { route = '/', loggedIn = false }: RenderOptions = {}) {
    // [IF] Must happen BEFORE render: AuthProvider reads the token in its first useState.
    if (loggedIn) setToken(makeToken())

    const queryClient = new QueryClient({
        defaultOptions: {
            queries: { retry: false },
            mutations: { retry: false },
        },
    })

    return render(
        <QueryClientProvider client={queryClient}>
            {/* initialEntries: the history stack to start with; the last entry is the current URL. */}
            <MemoryRouter initialEntries={[route]}>
                <AuthProvider>
                    <Routes>{routes}</Routes>
                </AuthProvider>
            </MemoryRouter>
        </QueryClientProvider>,
    )
}