import { useEffect, useReducer } from 'react'
import type { ReactNode } from 'react'
import type { Product } from '../api/types'
import { CartContext } from './cartContext'
import type { CartContextValue } from './cartContext'
import { MAX_LINES, cartReducer } from './cartReducer'
import type { CartItem } from './cartReducer'

// [CONSTANT] One localStorage key per user: devflow.cart.<userId>
const STORAGE_PREFIX = 'devflow.cart.'

// [FUNCTION] Reads a user's saved cart. Anything missing or broken → an empty cart.
//   (localStorage can contain anything: an old format, or text someone edited by hand.)
function loadCart(userId: string | null): CartItem[] {
    if (userId === null) return []
    try {
        const raw = localStorage.getItem(STORAGE_PREFIX + userId)
        if (raw === null) return []
        // [TYPE] "unknown": we don't trust the parsed value until we've checked it.
        const parsed: unknown = JSON.parse(raw)
        return Array.isArray(parsed) ? (parsed as CartItem[]) : []
    } catch {
        return []
    }
}

type CartProviderProps = {
    userId: string | null // null while the profile is loading: an in-memory cart that isn't saved
    children: ReactNode
}

// [COMPONENT]
export function CartProvider({ userId, children }: CartProviderProps) {
    // [HOOK] useReducer(reducer, initialArg, init):
    //   React calls init(initialArg), here loadCart(userId), ONCE, to build the starting state (lazy init).
    //   It returns the current state and a "dispatch" function that sends actions to the reducer. [BG-REDUCER 1]
    const [items, dispatch] = useReducer(cartReducer, userId, loadCart)

    // [EFFECT] After every change of items, save them. [BG-STORAGE 2]
    useEffect(() => {
        if (userId !== null) {
            localStorage.setItem(STORAGE_PREFIX + userId, JSON.stringify(items))
        }
    }, [userId, items])

    // [FUNCTION] Adds a product. Returns false (and changes nothing) if a NEW line wouldn't fit.
    function addItem(product: Product, quantity: number): boolean {
        const alreadyInCart = items.some((i) => i.productId === product.id)
        if (!alreadyInCart && items.length >= MAX_LINES) return false
        // [CALL] dispatch only DESCRIBES the change; the reducer decides the new cart.
        dispatch({
            type: 'add',
            item: { productId: product.id, name: product.name, price: product.price },
            quantity,
        })
        return true
    }

    // [VARIABLE]s: derived values, recalculated on every render (cheap for at most 20 lines).
    //   reduce: start at 0 and add each line's contribution (like Java's stream().reduce).
    const count = items.reduce((sum, i) => sum + i.quantity, 0)
    const estimatedTotal = items.reduce((sum, i) => sum + i.price * i.quantity, 0)

    const value: CartContextValue = {
        items,
        count,
        estimatedTotal,
        addItem,
        setQuantity: (productId, quantity) => dispatch({ type: 'setQuantity', productId, quantity }),
        removeItem: (productId) => dispatch({ type: 'remove', productId }),
        clear: () => dispatch({ type: 'clear' }),
        // [LAMBDA] "?.quantity ?? 0": the line's quantity, or 0 if find() returned undefined.
        quantityOf: (productId) => items.find((i) => i.productId === productId)?.quantity ?? 0,
    }

    return <CartContext value={value}>{children}</CartContext>
}