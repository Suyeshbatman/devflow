import { describe, expect, it } from 'vitest'
import { parseNotification } from './types'

describe('parseNotification', () => {
    it('accepts a SALE notification', () => {
        const body = JSON.stringify({
            type: 'SALE',
            orderId: 'o1',
            message: 'You sold 2 × Tool 1',
            unitsSold: 2,
            amount: 22,
            occurredAt: '2026-12-01T10:00:00Z',
        })
        // toMatchObject: the result has AT LEAST these fields with these values.
        expect(parseNotification(body)).toMatchObject({ type: 'SALE', amount: 22 })
    })

    it('accepts an AI_JOB notification', () => {
        const body = JSON.stringify({
            type: 'AI_JOB',
            jobId: 'j1',
            status: 'SUCCEEDED',
            message: 'Your PR summary is ready',
            occurredAt: '2026-12-01T10:00:00Z',
        })
        expect(parseNotification(body)?.type).toBe('AI_JOB')
    })

    it('ignores types it does not know (sent by a newer backend)', () => {
        expect(parseNotification(JSON.stringify({ type: 'PROMOTION', message: 'hi' }))).toBeNull()
    })

    it('returns null for text that is not JSON', () => {
        expect(parseNotification('this is not json')).toBeNull()
    })

    it('returns null for JSON that is not an object', () => {
        expect(parseNotification('42')).toBeNull()
        expect(parseNotification('null')).toBeNull()
    })
})