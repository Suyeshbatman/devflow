// [IMPORT] http: builds request handlers ("when GET /x is requested, answer this").
//          HttpResponse: builds responses (JSON body + status).
import { http, HttpResponse } from 'msw'
// [IMPORT] setupServer: the Node.js flavor of MSW (intercepts requests inside the test process).
import { setupServer } from 'msw/node'
import { TEST_USER } from './fixtures'

// [CONSTANT] Handlers every test starts with.
export const defaultHandlers = [
    // A relative path is matched against the page's origin, just like the app's own requests.
    http.get('/api/users/me', () => HttpResponse.json(TEST_USER)),
]

// [CONSTANT] The shared fake server. Started and reset in setup.ts.
export const server = setupServer(...defaultHandlers)