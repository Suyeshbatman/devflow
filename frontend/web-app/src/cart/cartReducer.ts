// [TYPE] One line in the cart. name and price are copies taken when it was added (for display only).
export type CartItem = {
    productId: string
    name: string
    price: number
    quantity: number
}

// [TYPE] A DISCRIMINATED UNION: each action has a different "type" and its own extra fields.
//   TypeScript uses "type" to know which fields exist: inside "case 'remove'" it knows there's a productId.
//   Omit<CartItem, 'quantity'> = CartItem without the quantity field.
export type CartAction =
    | { type: 'add'; item: Omit<CartItem, 'quantity'>; quantity: number }
    | { type: 'setQuantity'; productId: string; quantity: number }
    | { type: 'remove'; productId: string }
    | { type: 'clear' }

// [CONSTANT]s: the backend's own limits (OrderLineRequest @Max(100), CreateOrderRequest @Size(max = 20)).
export const MAX_QUANTITY = 100
export const MAX_LINES = 20

// [FUNCTION] Forces any number into a valid quantity: a whole number from 1 to 100.
//   Math.floor(2.7) = 2; "|| 1" turns NaN or 0 into 1.
export function clampQuantity(quantity: number): number {
    return Math.min(MAX_QUANTITY, Math.max(1, Math.floor(quantity) || 1))
}

// [FUNCTION] The REDUCER: (current cart, action) → NEW cart.
//   Rules: never modify "state" itself, always return a new array (React detects changes by identity).
//   No side effects here: no fetch, no localStorage, no randomness.
export function cartReducer(state: CartItem[], action: CartAction): CartItem[] {
    // [SWITCH] Picks the branch matching action.type.
    switch (action.type) {
        case 'add': {
            // [VARIABLE] Is this product already in the cart?
            const existing = state.find((i) => i.productId === action.item.productId)
            if (existing) {
                // [MAP] A new array where ONE line gets a new object with a bigger quantity; the others are reused.
                return state.map((i) =>
                    i.productId === action.item.productId ? { ...i, quantity: clampQuantity(i.quantity + action.quantity) } : i,
                )
            }
            // [IF] A new product, but the cart already has the maximum number of lines: leave it unchanged.
            if (state.length >= MAX_LINES) return state
            // [SPREAD] A new array: all old lines plus the new one at the end.
            return [...state, { ...action.item, quantity: clampQuantity(action.quantity) }]
        }

        case 'setQuantity':
            return state.map((i) =>
                i.productId === action.productId ? { ...i, quantity: clampQuantity(action.quantity) } : i,
            )

        case 'remove':
            // [FILTER] A new array WITHOUT the line whose id matches.
            return state.filter((i) => i.productId !== action.productId)

        case 'clear':
            return []
    }
}