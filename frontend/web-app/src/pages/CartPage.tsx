import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { placeOrder } from '../api/orders'
import { useCart } from '../cart/cartContext'
import { MAX_QUANTITY } from '../cart/cartReducer'
import type { CartItem } from '../cart/cartReducer'
import { formatPrice } from '../utils/format'

// [FUNCTION] The backend's messages contain product ids ("Product 8c1f... is not available").
//   Replace each id we know with the product's name, so the message makes sense to a person.
function describeOrderError(err: Error, items: CartItem[]): string {
    if (err instanceof ApiError && err.status >= 500) return 'The server is not available. Please try again.'
    if (err instanceof ApiError && err.status === 400) {
        // [REDUCE] Start from the message and apply one replacement per cart line.
        return items.reduce((msg, i) => msg.replaceAll(i.productId, `"${i.name}"`), err.message)
    }
    return err.message
}

// [COMPONENT]
export function CartPage() {
    const { items, estimatedTotal, setQuantity, removeItem, clear } = useCart()
    const queryClient = useQueryClient()
    const navigate = useNavigate()

    // [HOOK] The "place order" mutation. [BG-ORDER 3]
    const mutation = useMutation({
        mutationFn: placeOrder,
        onSuccess: (order) => {
            clear()
            // [CALL] "My orders" lists are now out of date.
            queryClient.invalidateQueries({ queryKey: ['orders'] })
            // [CALL] The order page can show the new order immediately, with no request.
            queryClient.setQueryData(['orders', 'detail', order.id], order)
            // [NAVIGATE] state = a one-time message for the next page (not in the URL).
            navigate(`/orders/${order.id}`, { state: { justPlaced: true } })
        },
    })

    function handlePlaceOrder() {
        // [CALL] Only ids and quantities go to the server. Prices come from the server's database.
        mutation.mutate({
            items: items.map((i) => ({ productId: i.productId, quantity: i.quantity })),
        })
    }

    if (items.length === 0) {
        return (
            <section className="panel">
                <h2>Your cart is empty</h2>
                <p className="muted">Find something useful in the marketplace.</p>
                <Link to="/products">Browse the marketplace</Link>
            </section>
        )
    }

    return (
        <section className="panel panel--wide">
            <h2>Your cart</h2>

            {/* [TABLE] Tabular data belongs in a real <table>: screen readers can announce rows and columns. */}
            <table className="table">
                <thead>
                <tr>
                    <th>Product</th>
                    <th className="num">Price</th>
                    <th className="num">Quantity</th>
                    <th className="num">Subtotal</th>
                    <th aria-label="Actions" />
                </tr>
                </thead>
                <tbody>
                {items.map((item) => (
                    <tr key={item.productId}>
                        <td>
                            <Link to={`/products/${item.productId}`}>{item.name}</Link>
                        </td>
                        <td className="num">{formatPrice(item.price)}</td>
                        <td className="num">
                            {/* [CONTROLLED INPUT] The value comes from the cart; typing dispatches setQuantity,
                    and the reducer keeps it between 1 and 100. */}
                            <input
                                className="qty-input"
                                type="number"
                                min={1}
                                max={MAX_QUANTITY}
                                value={item.quantity}
                                aria-label={`Quantity of ${item.name}`}
                                onChange={(e) => setQuantity(item.productId, Number(e.target.value))}
                            />
                        </td>
                        <td className="num">{formatPrice(item.price * item.quantity)}</td>
                        <td>
                            <button className="link-button" type="button" onClick={() => removeItem(item.productId)}>
                                Remove
                            </button>
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>

            <div className="cart-summary">
                <div>
                    <div className="cart-total">Estimated total: {formatPrice(estimatedTotal)}</div>
                    <p className="muted">The final price is confirmed by the server when you place the order.</p>
                </div>
                <div className="cart-actions">
                    <button className="button button--secondary" type="button" onClick={clear} disabled={mutation.isPending}>
                        Clear cart
                    </button>
                    <button className="button" type="button" onClick={handlePlaceOrder} disabled={mutation.isPending}>
                        {mutation.isPending ? 'Placing order...' : 'Place order'}
                    </button>
                </div>
            </div>

            {/* mutation.error is set after a failed attempt (and cleared when the next attempt starts). */}
            {mutation.error && (
                <p className="error" role="alert">
                    {describeOrderError(mutation.error, items)}
                </p>
            )}
        </section>
    )
}