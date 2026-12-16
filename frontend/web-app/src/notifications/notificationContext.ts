import { createContext, useContext } from 'react'
import type { ConnectionStatus, ReceivedNotification } from './types'

// [TYPE]
export type NotificationsContextValue = {
    status: ConnectionStatus
    notifications: ReceivedNotification[] // newest first, at most 20
    unreadCount: number
    toasts: ReceivedNotification[]        // the ones currently popped up
    dismissToast: (id: string) => void
    markAllRead: () => void
    clearAll: () => void
}

export const NotificationsContext = createContext<NotificationsContextValue | null>(null)

// [HOOK]
export function useNotifications(): NotificationsContextValue {
    const value = useContext(NotificationsContext)
    if (value === null) {
        throw new Error('useNotifications() must be used inside <NotificationsProvider>')
    }
    return value
}