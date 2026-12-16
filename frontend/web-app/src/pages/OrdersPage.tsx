import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router'
import { listMyOrders } from '../api/orders'
import type { Order } from '../api/types'
import { formatDateTime, formatPrice } from '../utils/format'

const PAGE_SIZE = 10

// [FUNCTION] "Git Hooks Pro ×2 + 1 more"
function summarize(order: Order): string {
    const [first, ...rest] = order.items // [DESTRUCTURING] the first element, then "the rest" as an array
    if (!first) return '(no items)'
    const head = `${first.productName} ×${first.quantity}`
    return rest.length > 0 ? `${head} + ${rest.length} more` : head
}

// [COMPONENT]
export function OrdersPage() {
    const [searchParams, setSearchParams] = useSearchParams()
    const page = Math.max(0, Number(searchParams.get('page')) || 0)

    const { data, isPending, isError, error, isPlaceholderData } = useQuery({
        queryKey: ['orders', 'list', { page }],
        queryFn: () => listMyOrders(page, PAGE_SIZE),
        placeholderData: keepPreviousData,
    })

    // [FUNCTION] Page 0 = no parameter (a cleaner URL).
    function goTo(newPage: number) {
        setSearchParams(newPage === 0 ? {} : { page: String(newPage) })
    }

    if (isPending) return <p>Loading your orders...</p>
    if (isError) return <p className="error">Could not load your orders: {error.message}</p>

    if (data.content.length === 0) {
        return (
            <section className="panel">
                <h2>My orders</h2>
                <p className="muted">You haven't placed any orders yet.</p>
                <Link to="/products">Browse the marketplace</Link>
            </section>
        )
    }

    return (
        <section className="panel panel--wide">
            <h2>My orders</h2>
            <table className={isPlaceholderData ? 'table is-stale' : 'table'}>
                <thead>
                <tr>
                    <th>Placed</th>
                    <th>Items</th>
                    <th className="num">Total</th>
                    <th>Status</th>
                    <th aria-label="Actions" />
                </tr>
                </thead>
                <tbody>
                {data.content.map((order) => (
                    <tr key={order.id}>
                        <td>{formatDateTime(order.createdAt)}</td>
                        <td>{summarize(order)}</td>
                        <td className="num">{formatPrice(order.totalAmount)}</td>
                        <td>
                            <span className="badge">{order.status}</span>
                        </td>
                        <td>
                            <Link to={`/orders/${order.id}`}>View</Link>
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>

            {data.totalPages > 1 && (
                <div className="pagination">
                    <button className="button button--secondary" type="button" disabled={data.first} onClick={() => goTo(page - 1)}>
                        Previous
                    </button>
                    <span>
            Page {data.page + 1} of {data.totalPages}
          </span>
                    <button
                        className="button button--secondary"
                        type="button"
                        disabled={data.last || isPlaceholderData}
                        onClick={() => goTo(page + 1)}
                    >
                        Next
                    </button>
                </div>
            )}
        </section>
    )
}