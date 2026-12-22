import { useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getMyProductStats, getMySellerStats, getTopProducts } from '../api/analytics'
import type { ProductStats } from '../api/analytics'
import { useAuth } from '../auth/authContext'
import { RevenueBarChart } from '../components/RevenueBarChart'
import { StatCard } from '../components/StatCard'
import { formatDateTime, formatPrice } from '../utils/format'

// [CONSTANT] Choices for the admin ranking size (the backend clamps to 1..50 anyway).
const TOP_LIMITS = [5, 10, 20]

// [COMPONENT]
export function SalesPage() {
    const { user } = useAuth()
    const isAdmin = user?.role === 'ADMIN'
    const canSell = isAdmin || user?.role === 'DEVELOPER'

    const [topLimit, setTopLimit] = useState(5)

    // [HOOK]s: three independent queries; they run IN PARALLEL. [BG-QUERIES 4]
    //   enabled: false = don't fetch at all (e.g. a VIEWER, or an admin-only endpoint for a non-admin).
    const stats = useQuery({
        queryKey: ['analytics', 'seller', 'me'],
        queryFn: getMySellerStats,
        enabled: canSell,
    })
    const products = useQuery({
        queryKey: ['analytics', 'seller', 'me', 'products'],
        queryFn: getMyProductStats,
        enabled: canSell,
    })
    const top = useQuery({
        queryKey: ['analytics', 'top', { limit: topLimit }],
        queryFn: () => getTopProducts(topLimit),
        enabled: isAdmin,
        placeholderData: keepPreviousData, // keep the old chart visible while a different size loads
    })

    // --- Early returns (after all hooks) ---

    if (!user) return <p>Loading...</p>

    if (!canSell) {
        return (
            <section className="panel">
                <h2>Sales dashboard</h2>
                <p className="muted">Your account role ({user.role}) can buy but not sell, so there are no sales to show.</p>
                <Link to="/products">Browse the marketplace</Link>
            </section>
        )
    }

    // [VARIABLE] Is anything refreshing in the background? (Shown as a small "Updating..." note.)
    const refreshing = stats.isFetching || products.isFetching || top.isFetching

    return (
        <section className="sales">
            <div className="page-header">
                <h2>My sales</h2>
                <span className="muted">{refreshing ? 'Updating...' : 'Updates automatically when you make a sale.'}</span>
            </div>

            {/* ---------- Totals ---------- */}
            {stats.isPending ? (
                <p>Loading your totals...</p>
            ) : stats.isError ? (
                <p className="error">Could not load your totals: {stats.error.message}</p>
            ) : (
                <div className="stat-grid">
                    <StatCard label="Revenue" value={formatPrice(stats.data.revenue)} />
                    <StatCard label="Units sold" value={stats.data.unitsSold.toLocaleString()} />
                    <StatCard label="Orders" value={stats.data.orderCount.toLocaleString()} hint="orders that included your products" />
                    <StatCard
                        label="Average per order"
                        // Avoid dividing by zero: no orders → an em dash.
                        value={stats.data.orderCount > 0 ? formatPrice(stats.data.revenue / stats.data.orderCount) : '—'}
                    />
                    <StatCard
                        label="Last sale"
                        value={stats.data.lastSoldAt ? formatDateTime(stats.data.lastSoldAt) : 'No sales yet'}
                    />
                </div>
            )}

            {/* ---------- Your products ---------- */}
            <section className="panel panel--full">
                {products.isPending ? (
                    <p>Loading your products...</p>
                ) : products.isError ? (
                    <p className="error">Could not load your products: {products.error.message}</p>
                ) : products.data.length === 0 ? (
                    <>
                        <h3>Revenue by product</h3>
                        <p className="muted">
                            No sales yet. When someone buys one of your products, it appears here within seconds.
                        </p>
                    </>
                ) : (
                    <>
                        <RevenueBarChart data={products.data} caption="Revenue by product" />
                        <StatsTable rows={products.data} showSeller={false} />
                    </>
                )}
            </section>

            {/* ---------- Admin: the whole platform ---------- */}
            {isAdmin && (
                <section className="panel panel--full">
                    <div className="section-header">
                        <h3>Top products (all sellers)</h3>
                        <label className="field field--inline field--compact">
                            Show
                            <select value={topLimit} onChange={(e) => setTopLimit(Number(e.target.value))}>
                                {TOP_LIMITS.map((n) => (
                                    <option key={n} value={n}>
                                        Top {n}
                                    </option>
                                ))}
                            </select>
                        </label>
                    </div>

                    {top.isPending ? (
                        <p>Loading the ranking...</p>
                    ) : top.isError ? (
                        <p className="error">Could not load the ranking: {top.error.message}</p>
                    ) : top.data.length === 0 ? (
                        <p className="muted">No sales on the platform yet.</p>
                    ) : (
                        <div className={top.isPlaceholderData ? 'is-stale' : undefined}>
                            <RevenueBarChart data={top.data} caption={`Top ${topLimit} products by revenue`} />
                            <StatsTable rows={top.data} showSeller />
                        </div>
                    )}
                </section>
            )}
        </section>
    )
}

// [COMPONENT] Not exported: the exact numbers behind a chart (also the accessible "table view").
function StatsTable({ rows, showSeller }: { rows: ProductStats[]; showSeller: boolean }) {
    return (
        <table className="table">
            <thead>
            <tr>
                <th>Product</th>
                {showSeller && <th>Seller</th>}
                <th className="num">Units</th>
                <th className="num">Orders</th>
                <th className="num">Revenue</th>
                <th>Last sold</th>
            </tr>
            </thead>
            <tbody>
            {rows.map((r) => (
                <tr key={r.productId}>
                    {/* The product may have been archived since; its page would then say "not found". */}
                    <td>
                        <Link to={`/products/${r.productId}`}>{r.productName}</Link>
                    </td>
                    {showSeller && <td className="mono">{r.sellerId.slice(0, 8)}</td>}
                    <td className="num">{r.unitsSold.toLocaleString()}</td>
                    <td className="num">{r.orderCount.toLocaleString()}</td>
                    <td className="num">{formatPrice(r.revenue)}</td>
                    <td>{formatDateTime(r.lastSoldAt)}</td>
                </tr>
            ))}
            </tbody>
        </table>
    )
}