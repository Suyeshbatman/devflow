import { useQuery } from '@tanstack/react-query'
import { Link, useLocation, useParams } from 'react-router'
import { ApiError } from '../api/client'
import { getOrder } from '../api/orders'
import { formatDateTime, formatPrice } from '../utils/format'

// [COMPONENT]
export function OrderDetailPage() {
    const { id = '' } = useParams()
    const location = useLocation()
    // [VARIABLE] The one-time flag the cart page passed with navigate(..., { state }).
    const justPlaced = (location.state as { justPlaced?: boolean } | null)?.justPlaced === true

    const { data: order, isPending, isError, error } = useQuery({
        queryKey: ['orders', 'detail', id],
        queryFn: () => getOrder(id),
    })

    if (isPending) return <p>Loading order...</p>

    if (isError) {
        const notFound = error instanceof ApiError && (error.status === 404 || error.status === 400)
        return (
            <section className="panel">
                <h2>{notFound ? 'Order not found' : 'Something went wrong'}</h2>
                <p className="muted">{notFound ? 'This order does not exist or is not yours.' : error.message}</p>
                <Link to="/orders">Back to my orders</Link>
            </section>
        )
    }

    return (
        <section className="panel panel--wide">
            <Link to="/orders" className="back-link">
                ← Back to my orders
            </Link>

            {justPlaced && (
                <p className="banner-success" role="status">
                    Thank you! Your order was placed.
                </p>
            )}

            <div className="detail-header">
                <div>
                    {/* .slice(0, 8): the first 8 characters of the UUID, a short readable reference. */}
                    <h2>Order {order.id.slice(0, 8)}</h2>
                    <p className="muted">Placed {formatDateTime(order.createdAt)}</p>
                </div>
                <span className="badge">{order.status}</span>
            </div>

            <table className="table">
                <thead>
                <tr>
                    <th>Product</th>
                    <th className="num">Unit price</th>
                    <th className="num">Quantity</th>
                    <th className="num">Subtotal</th>
                </tr>
                </thead>
                <tbody>
                {order.items.map((item) => (
                    <tr key={item.productId}>
                        {/* productName is the SNAPSHOT, so it shows the name at purchase time even if the seller renamed it. */}
                        <td>
                            <Link to={`/products/${item.productId}`}>{item.productName}</Link>
                        </td>
                        <td className="num">{formatPrice(item.unitPrice)}</td>
                        <td className="num">{item.quantity}</td>
                        <td className="num">{formatPrice(item.lineTotal)}</td>
                    </tr>
                ))}
                </tbody>
                <tfoot>
                <tr>
                    <td colSpan={3} className="num">
                        <strong>Total</strong>
                    </td>
                    <td className="num">
                        <strong>{formatPrice(order.totalAmount)}</strong>
                    </td>
                </tr>
                </tfoot>
            </table>
        </section>
    )
}