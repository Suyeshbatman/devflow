import { createContext, useContext } from 'react'
import type { Product } from '../api/types'
import type { CartItem } from './cartReducer'

// [TYPE] Everything components can get from useCart().
export type CartContextValue = {
    items: CartItem[]
    count: number                                             // total units (2 × A + 1 × B = 3)
    estimatedTotal: number                                    // based on the prices when added
    addItem: (product: Product, quantity: number) => boolean  // false = the cart is full
    setQuantity: (productId: string, quantity: number) => void
    removeItem: (productId: string) => void
    clear: () => void
    quantityOf: (productId: string) => number                 // 0 if not in the cart
}

export const CartContext = createContext<CartContextValue | null>(null)

// [HOOK]
export function useCart(): CartContextValue {
    const value = useContext(CartContext)
    if (value === null) {
        throw new Error('useCart() must be used inside <CartProvider>')
    }
    return value
}