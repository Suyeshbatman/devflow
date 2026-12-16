import { useQuery } from '@tanstack/react-query'
// useParams: the values of ":placeholders" in the current route's path.
import { Link, useParams } from 'react-router'
import { ApiError } from '../api/client'
import { CATEGORY_LABELS, getProduct } from '../api/products'
import { useAuth } from '../auth/authContext'
import { formatDate, formatPrice } from '../utils/format'
import { AddToCart } from '../components/AddToCart'

// [COMPONENT]
export function ProductDetailPage() {
    // [HOOK] For /products/8c1f..., this gives { id: '8c1f...' }.
    //   "= ''" is a default in case it's missing (it can't be on this route, but TypeScript can't know that).
    const { id = '' } = useParams()
    const { user } = useAuth()

    // [HOOK] A separate cache entry per product id.
    const { data: product, isPending, isError, error } = useQuery({
        queryKey: ['products', 'detail', id],
        queryFn: () => getProduct(id),
    })

    if (isPending) return <p>Loading product...</p>

    if (isError) {
        // [VARIABLE] 404 = missing or archived; 400 = the id in the URL isn't a valid UUID.
        const notFound = error instanceof ApiError && (error.status === 404 || error.status === 400)
        return (
            <section className="panel">
                <h2>{notFound ? 'Product not found' : 'Something went wrong'}</h2>
                <p className="muted">
                    {notFound ? 'This product does not exist or is no longer for sale.' : error.message}
                </p>
                <Link to="/products">Back to the marketplace</Link>
            </section>
        )
    }

    // [VARIABLE] Is the logged-in user the seller?
    const isMine = user?.id === product.sellerId

    return (
        <section className="panel panel--wide">
            <Link to="/products" className="back-link">
                ← Back to the marketplace
            </Link>

            <div className="detail-header">
                <div>
                    <span className="badge">{CATEGORY_LABELS[product.category]}</span>
                    <h2>{product.name}</h2>
                </div>
                <span className="price price--large">{formatPrice(product.price)}</span>
            </div>

            {/* "pre-line" in the CSS keeps the line breaks the seller typed. */}
            <p className="description">{product.description}</p>

            <dl className="details">
                <dt>Seller</dt>
                <dd className="mono">
                    {product.sellerId}
                    {isMine && ' (you)'}
                </dd>
                <dt>Listed on</dt>
                <dd>{formatDate(product.createdAt)}</dd>
                <dt>Last updated</dt>
                <dd>{formatDate(product.updatedAt)}</dd>
            </dl>
            {/* [CONDITIONAL] The backend refuses to sell you your own product, so don't offer it.
          (The server still checks it; this is only for a nicer experience.) */}
            {isMine ? (
                <p className="muted">This is your product, so you can't buy it.</p>
            ) : (
                <AddToCart product={product} />
            )}
        </section>
    )
}