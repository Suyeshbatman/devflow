// [TYPE] Mirrors SaleNotification.java (notification-service, Phase 3.4).
export type SaleNotification = {
    type: 'SALE'
    orderId: string
    message: string // ready to display: "You sold 2 × Git Hooks Pro"
    unitsSold: number
    amount: number
    occurredAt: string
}

// [TYPE] Mirrors AiJobNotification.java (notification-service, Phase 4.5).
export type AiJobNotification = {
    type: 'AI_JOB'
    jobId: string
    status: 'SUCCEEDED' | 'FAILED'
    message: string // "Your PR summary is ready" / "... failed"
    occurredAt: string
}

// [TYPE] Either kind. Checking .type narrows it: inside "if (n.type === 'SALE')", TypeScript knows n has amount.
export type AppNotification = SaleNotification | AiJobNotification

// [TYPE] A received alert as we keep it: our own id (for React keys) and a read flag.
export type ReceivedNotification = {
    id: string
    data: AppNotification
    read: boolean
}

// [TYPE] The live connection's state, shown as the colored dot on the bell.
export type ConnectionStatus = 'off' | 'connecting' | 'connected' | 'reconnecting' | 'error'

// [FUNCTION] Turns a STOMP message body into an AppNotification, or null for anything unexpected.
//   Data from the network is untrusted: never assume its shape.
export function parseNotification(body: string): AppNotification | null {
    try {
        const value: unknown = JSON.parse(body)
        if (typeof value !== 'object' || value === null) return null
        // [CAST] Look at just the "type" field first.
        const type = (value as { type?: unknown }).type
        // Unknown types (added to the backend later) are ignored instead of breaking the app.
        return type === 'SALE' || type === 'AI_JOB' ? (value as AppNotification) : null
    } catch {
        return null
    }
}