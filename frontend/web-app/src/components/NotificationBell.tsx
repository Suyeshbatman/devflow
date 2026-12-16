import { useState } from 'react'
import { useNotifications } from '../notifications/notificationContext'
import type { ConnectionStatus } from '../notifications/types'
import { formatDateTime, formatPrice } from '../utils/format'

// [CONSTANT] Human text for each status (also used as the dot's tooltip).
const STATUS_LABELS: Record<ConnectionStatus, string> = {
    off: 'Live updates off',
    connecting: 'Connecting...',
    connected: 'Live',
    reconnecting: 'Reconnecting...',
    error: 'Live updates rejected (try logging in again)',
}

// [COMPONENT]
export function NotificationBell() {
    const { status, notifications, unreadCount, markAllRead, clearAll } = useNotifications()
    const [open, setOpen] = useState(false)

    // [FUNCTION] Closing the list marks everything read, so the highlight lasts while it's open.
    function toggle() {
        if (open) markAllRead()
        setOpen(!open)
    }

    return (
        <div className="bell">
            <button
                className="bell__button"
                type="button"
                onClick={toggle}
                aria-expanded={open}
                aria-label={`Notifications, ${unreadCount} unread. ${STATUS_LABELS[status]}`}
            >
                {/* 🔔 as text: no image file needed. */}
                <span aria-hidden="true">🔔</span>
                {unreadCount > 0 && <span className="bell__count">{unreadCount}</span>}
                <span className={`status-dot status-dot--${status}`} title={STATUS_LABELS[status]} />
            </button>

            {open && (
                <div className="bell__panel">
                    <div className="bell__header">
                        <strong>Notifications</strong>
                        <span className="muted">{STATUS_LABELS[status]}</span>
                    </div>

                    {notifications.length === 0 ? (
                        <p className="muted bell__empty">Nothing yet. Alerts appear here live.</p>
                    ) : (
                        <ul className="bell__list">
                            {notifications.map((item) => {
                                const n = item.data
                                return (
                                    <li key={item.id} className={item.read ? 'bell__item' : 'bell__item bell__item--unread'}>
                                        <div>{n.message}</div>
                                        <small className="muted">
                                            {n.type === 'SALE' ? `${formatPrice(n.amount)} · ` : `${n.status} · `}
                                            {formatDateTime(n.occurredAt)}
                                        </small>
                                    </li>
                                )
                            })}
                        </ul>
                    )}

                    {notifications.length > 0 && (
                        <button className="link-button bell__clear" type="button" onClick={clearAll}>
                            Clear all
                        </button>
                    )}
                </div>
            )}
        </div>
    )
}