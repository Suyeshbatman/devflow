import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
// QueryClient = the cache + its settings; QueryClientProvider = makes it available to all components.
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
// A floating dev panel that shows every cached query.
import { ReactQueryDevtools } from '@tanstack/react-query-devtools'
import { BrowserRouter } from 'react-router'
import './index.css'
import App from './App.tsx'
import { ApiError } from './api/client'
import { AuthProvider } from './auth/AuthProvider'

// [CONSTANT] One client for the whole app, created OUTSIDE any component so it's never recreated by a re-render.
const queryClient = new QueryClient({
    defaultOptions: {
        queries: {
            // [OPTION] For 30 seconds after fetching, data counts as "fresh": revisiting a page reuses it
            //          with NO new request. After that it's "stale": still shown instantly, but refetched in the background.
            staleTime: 30_000, // "_" is just a digit separator for readability (30000)

            // [OPTION] Retry policy. [LAMBDA] Called after each failure with the count so far and the error.
            //   4xx errors (404, 400, 401, 403) won't fix themselves, so never retry them.
            //   Network errors and 5xx may be temporary: retry up to 2 times.
            retry: (failureCount, error) => {
                if (error instanceof ApiError && error.status < 500) return false
                return failureCount < 2
            },
        },
    },
})

createRoot(document.getElementById('root')!).render(
    <StrictMode>
        {/* [PROVIDER] Every component below can use useQuery / useMutation / useQueryClient. */}
        <QueryClientProvider client={queryClient}>
            <BrowserRouter>
                <AuthProvider>
                    <App />
                </AuthProvider>
            </BrowserRouter>
            {/* [DEV TOOL] A small flower icon in the corner; click it to inspect the cache. Not in production builds. */}
            <ReactQueryDevtools initialIsOpen={false} />
        </QueryClientProvider>
    </StrictMode>,
)
