import { http, HttpResponse } from 'msw'
// [IMPORT] vi: Vitest's toolbox for fakes ("mocks"), timers, spies...
import { afterEach, describe, expect, it, vi } from 'vitest'
import { server } from '../test/server'
import { makeToken } from '../test/fixtures'
import { ApiError, apiFetch, getToken, readRateLimit, setToken, setUnauthorizedHandler } from './client'

describe('readRateLimit', () => {
    it('reads limit and remaining', () => {
        const headers = new Headers({ 'X-RateLimit-Limit': '20', 'X-RateLimit-Remaining': '17' })
        expect(readRateLimit(headers)).toEqual({ limit: 20, remaining: 17 })
    })

    it('returns null when the headers are missing', () => {
        expect(readRateLimit(new Headers())).toBeNull()
    })

    it('returns null when there is no response at all', () => {
        expect(readRateLimit(null)).toBeNull()
    })

    it('never reports a negative remaining count', () => {
        const headers = new Headers({ 'X-RateLimit-Limit': '20', 'X-RateLimit-Remaining': '-1' })
        expect(readRateLimit(headers)?.remaining).toBe(0)
    })
})

describe('getToken', () => {
    it('returns a token that has not expired', () => {
        setToken(makeToken(60))
        expect(getToken()).not.toBeNull()
    })

    it('deletes and ignores an expired token', () => {
        setToken(makeToken(-60)) // expired a minute ago
        expect(getToken()).toBeNull()
        expect(localStorage.getItem('devflow.token')).toBeNull()
    })

    it('treats a malformed token as expired', () => {
        setToken('not-a-jwt')
        expect(getToken()).toBeNull()
    })
})

describe('ApiError.retryAfterSeconds', () => {
    it('reads Retry-After in seconds', () => {
        const err = new ApiError(429, 'Too many', null, new Headers({ 'Retry-After': '120' }))
        expect(err.retryAfterSeconds).toBe(120)
    })

    it('is null without the header', () => {
        expect(new ApiError(429, 'Too many', null).retryAfterSeconds).toBeNull()
    })
})

describe('apiFetch', () => {
    // [HOOK] Undo the handler registration below, so other tests aren't affected.
    afterEach(() => setUnauthorizedHandler(null))

    it('sends the token, and on a 401 clears it and reports the end of the session', async () => {
        // Arrange: logged in, a fake "session ended" listener, and an endpoint that answers 401.
        setToken(makeToken())
        // [MOCK] vi.fn() = a fake function that records how it was called.
        const onUnauthorized = vi.fn()
        setUnauthorizedHandler(onUnauthorized)

        let authorizationHeader: string | null = null
        server.use(
            http.get('/api/anything', ({ request }) => {
                authorizationHeader = request.headers.get('Authorization')
                return HttpResponse.json({ status: 401, detail: 'Token expired' }, { status: 401 })
            }),
        )

        // Act + Assert: the Promise REJECTS with an ApiError. [BG-ASYNC 3]
        await expect(apiFetch('/api/anything')).rejects.toBeInstanceOf(ApiError)

        expect(authorizationHeader).toMatch(/^Bearer /)    // the token was sent
        expect(getToken()).toBeNull()                       // and then cleared
        expect(onUnauthorized).toHaveBeenCalledOnce()       // and the app was told
    })
})