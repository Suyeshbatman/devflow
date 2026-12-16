import { useEffect } from 'react'
import { useNotifications } from '../notifications/notificationContext'
import type { ReceivedNotification } from '../notifications/types'
import { formatPrice } from '../utils/format'

// [CONSTANT]
const TOAST_DURATION_MS = 6000

// [TYPE]
type ToastProps = {
    item: ReceivedNotification
    onDismiss: (id: string) => void
}

// [COMPONENT] One toast. Not exported: only Toaster uses it.
function Toast({ item, onDismiss }: ToastProps) {
    // [EFFECT] Start a timer when this toast appears; cancel it if the toast goes away first. [BG-TIMER 4]
    useEffect(() => {
        // [CALL] setTimeout(fn, ms): the browser calls fn once, after ms milliseconds. Returns an id.
        const timer = setTimeout(() => onDismiss(item.id), TOAST_DURATION_MS)
        // [CLEANUP] clearTimeout(id) cancels it (e.g. you clicked × before the 6 seconds were up).
        return () => clearTimeout(timer)
    }, [item.id, onDismiss])

    // [VARIABLE] Narrowing: in each branch, TypeScript knows exactly which fields exist.
    const n = item.data
    const title = n.type === 'SALE' ? 'New sale' : n.status === 'SUCCEEDED' ? 'AI job finished' : 'AI job failed'
    const detail = n.type === 'SALE' ? `${formatPrice(n.amount)} · ${n.unitsSold} unit(s)` : `Job ${n.jobId.slice(0, 8)}`

    return (
        <div className={`toast toast--${n.type === 'SALE' ? 'sale' : n.status === 'FAILED' ? 'failed' : 'ai'}`}>
            <div>
                <strong>{title}</strong>
                <p>{n.message}</p>
                <small className="muted">{detail}</small>
            </div>
            <button className="toast__close" type="button" aria-label="Dismiss" onClick={() => onDismiss(item.id)}>
                ×
            </button>
        </div>
    )
}

// [COMPONENT] The stack. aria-live="polite": screen readers announce new toasts without interrupting.
export function Toaster() {
    const { toasts, dismissToast } = useNotifications()
    return (
        <div className="toaster" aria-live="polite">
            {toasts.map((t) => (
                <Toast key={t.id} item={t} onDismiss={dismissToast} />
            ))}
        </div>
    )
}