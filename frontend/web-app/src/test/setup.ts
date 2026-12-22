// [IMPORT] Side-effect import: adds toBeInTheDocument(), toHaveTextContent()... to Vitest's expect.
import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterAll, afterEach, beforeAll } from 'vitest'
import { server } from './server'

// [HOOK] Once, before the first test in each file. [BG-MSW 2]
//   onUnhandledRequest: 'error' → a request with no matching handler FAILS the test.
beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))

// [HOOK] After EVERY test: start the next one from a clean slate. [BG-CLEANUP 4]
afterEach(() => {
    server.resetHandlers() // drop handlers added with server.use(...); keep the defaults
    cleanup()              // unmount everything render() mounted
    localStorage.clear()   // no token or cart leaks into the next test
})

// [HOOK] Once, after the last test in the file.
afterAll(() => server.close())