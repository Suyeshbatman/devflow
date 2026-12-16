import { useState } from 'react'
import { Link } from 'react-router'
import type { Product } from '../api/types'
import { useCart } from '../cart/cartContext'
import { MAX_LINES, MAX_QUANTITY, clampQuantity } from '../cart/cartReducer'

type AddToCartProps = {
    product: Product
}

// [COMPONENT]
export function AddToCart({ product }: AddToCartProps) {
    const { addItem, quantityOf } = useCart()
    // [HOOK] Local state: what's typed in the quantity box, and the last message shown.
    const [quantity, setQuantity] = useState(1)
    const [message, setMessage] = useState<string | null>(null)

    // [VARIABLE] Read from the cart context, so it updates as soon as the cart changes.
    const inCart = quantityOf(product.id)

    function handleAdd() {
        const qty = clampQuantity(quantity)
        const added = addItem(product, qty)
        setMessage(added ? `Added ${qty} to your cart.` : `Your cart is full (at most ${MAX_LINES} different products).`)
        setQuantity(1)
    }

    return (
        <div className="add-to-cart">
            <label className="field field--inline" htmlFor="quantity">
                Quantity
                {/* Number(...) converts the typed text; an empty box gives 0, which clampQuantity turns into 1. */}
                <input
                    id="quantity"
                    type="number"
                    min={1}
                    max={MAX_QUANTITY}
                    value={quantity}
                    onChange={(e) => setQuantity(Number(e.target.value))}
                />
            </label>
            <button className="button" type="button" onClick={handleAdd}>
                Add to cart
            </button>

            {inCart > 0 && (
                <span className="muted">
          In your cart: {inCart} · <Link to="/cart">View cart</Link>
        </span>
            )}
            {/* role="status" = a polite announcement for screen readers. */}
            {message && (
                <p className="success" role="status">
                    {message}
                </p>
            )}
        </div>
    )
}