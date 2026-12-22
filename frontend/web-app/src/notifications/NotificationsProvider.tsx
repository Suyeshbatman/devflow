import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
// [IMPORT] Client: the STOMP client class (it manages the WebSocket, frames, heartbeats and reconnects).
import { Client } from '@stomp/stompjs'
import { getToken } from '../api/client'
import { NotificationsContext } from './notificationContext'
import type { NotificationsContextValue } from './notificationContext'
import { parseNotification } from './types'
import type { ConnectionStatus, ReceivedNotification } from './types'

// [CONSTANT] How many alerts to keep in the bell's list.
const MAX_ITEMS = 20

// [FUNCTION] ws://localhost:5173/ws in development; wss:// when the page itself uses https (Phase 7).
//   window.location.host = "localhost:5173", so the request goes to the Vite proxy.
function webSocketUrl(): string {
    const scheme = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    return `${scheme}//${window.location.host}/ws`
}

type NotificationsProviderProps = {
    enabled: boolean // true once the user's profile has loaded
    children: ReactNode
}

// [COMPONENT]
export function NotificationsProvider({ enabled, children }: NotificationsProviderProps) {
    const queryClient = useQueryClient()

    // [HOOK] Initial status from props. (The provider is remounted on user change, so this runs per user.)
    const [status, setStatus] = useState<ConnectionStatus>(enabled ? 'connecting' : 'off')
    const [notifications, setNotifications] = useState<ReceivedNotification[]>([])
    // [HOOK] Ids of the alerts currently shown as toasts (oldest first).
    const [toastIds, setToastIds] = useState<string[]>([])

    // [EFFECT] Open the connection when enabled; close it in the cleanup. [BG-SOCKET 1]
    useEffect(() => {
        if (!enabled) return

        // [VARIABLE] One client per effect run. The callbacks below refer to it by name.
        const client = new Client({
            brokerURL: webSocketUrl(),
            // [OPTION] After an unexpected close, try again after 5 seconds. [BG-RECONNECT 3]
            reconnectDelay: 5000,
            // [OPTION] Exchange "still alive" signals every 10 s in both directions, to detect dead connections.
            heartbeatIncoming: 10000,
            heartbeatOutgoing: 10000,

            // [CALLBACK] Runs before EVERY connection attempt, including reconnects.
            beforeConnect: () => {
                const token = getToken() // null if missing or expired
                if (token === null) {
                    setStatus('off')
                    void client.deactivate() // "void" = we deliberately don't wait for the returned Promise
                    return
                }
                // [PROPERTY] Headers for the STOMP CONNECT frame; the server's StompAuthChannelInterceptor reads it.
                client.connectHeaders = { Authorization: `Bearer ${token}` }
            },

            // [CALLBACK] The server accepted CONNECT (it answered with a CONNECTED frame).
            onConnect: () => {
                setStatus('connected')
                // [CALL] SUBSCRIBE to MY personal queue. The callback runs for every MESSAGE frame. [BG-PUSH 2]
                client.subscribe('/user/queue/notifications', (message) => {
                    const data = parseNotification(message.body)
                    if (data === null) return

                    // crypto.randomUUID(): the browser's built-in UUID generator, for a unique React key.
                    const item: ReceivedNotification = { id: crypto.randomUUID(), data, read: false }
                    // [FUNCTIONAL UPDATES] Based on the latest state, even if several messages arrive quickly.
                    setNotifications((prev) => [item, ...prev].slice(0, MAX_ITEMS))
                    setToastIds((prev) => [...prev, item.id])

                    // [CALL] Cached data related to this event is now out of date. These match no queries yet;
                    //        they're ready for the AI and analytics pages in the next steps.
                    if (data.type === 'AI_JOB') void queryClient.invalidateQueries({ queryKey: ['ai', 'jobs'] })
                    if (data.type === 'SALE') {
                        setTimeout(() => void queryClient.invalidateQueries({ queryKey: ['analytics'] }), 1500)
                    }
                })
            },

            // [CALLBACK] The WebSocket closed (service stopped, network lost...). The library will retry.
            onWebSocketClose: () => {
                setStatus((prev) => (prev === 'connected' || prev === 'connecting' ? 'reconnecting' : prev))
            },

            // [CALLBACK] The server sent an ERROR frame, e.g. "Invalid token". Retrying wouldn't help: stop.
            onStompError: (frame) => {
                console.warn('Notifications connection rejected:', frame.headers.message)
                setStatus('error')
                void client.deactivate()
            },
        })

        // [CALL] Start: open the WebSocket, then send CONNECT (after beforeConnect).
        client.activate()

        // [CLEANUP] Runs on unmount (logout / user switch). Closes the socket and stops reconnecting.
        return () => {
            void client.deactivate()
        }
        // setState functions never change, so they don't need to be listed; queryClient is stable too.
    }, [enabled, queryClient])

    // [HOOK] useCallback keeps the SAME function object across renders (unless its dependencies change).
    //   Toast components use it as an effect dependency, so a new function on every render would
    //   restart their timers. The empty array means "never recreate it".
    const dismissToast = useCallback((id: string) => {
        setToastIds((prev) => prev.filter((t) => t !== id))
    }, [])

    // [VARIABLE]s: derived on each render.
    const unreadCount = notifications.filter((n) => !n.read).length
    // Look up each toast id; "flatMap" with [] for "not found" both maps and drops missing ones.
    const toasts = toastIds.flatMap((id) => notifications.filter((n) => n.id === id))

    const value: NotificationsContextValue = {
        status,
        notifications,
        unreadCount,
        toasts,
        dismissToast,
        markAllRead: () => setNotifications((prev) => prev.map((n) => (n.read ? n : { ...n, read: true }))),
        clearAll: () => {
            setNotifications([])
            setToastIds([])
        },
    }

    return <NotificationsContext value={value}>{children}</NotificationsContext>
}