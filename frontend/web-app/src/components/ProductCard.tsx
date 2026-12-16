import {Link} from 'react-router'
import {CATEGORY_LABELS} from '../api/products'
import type {Product} from '../api/types'
import {formatPrice} from '../utils/format'

// Props: just the product to show (data down; no callbacks, because the Link handles navigation).
type ProductCardProps = {
    product: Product
}

export function ProductCard({product}: ProductCardProps){
    return (
        // A template string builds the URL: /products/<id>. The whole card is clickable.
        <Link to = {`/products/${product.id}`} className="card product-card">
            <span className = "badge"> {CATEGORY_LABELS[product.category]}</span>
            <h3>{product.name}</h3>
            <p className="product-card__desc">{product.description}</p>
            <span className="price">{formatPrice(product.price)}</span>
        </Link>
    )
}