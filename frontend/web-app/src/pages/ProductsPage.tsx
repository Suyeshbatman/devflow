// useQuery: read server data. keepPreviousData: keep showing the old page while the next one loads.
import { keepPreviousData, useQuery } from '@tanstack/react-query'
// useSearchParams: read/write the "?a=b&c=d" part of the URL.
import { Link, useSearchParams } from 'react-router'
import { CATEGORY_LABELS, PRODUCT_CATEGORIES, listProducts } from '../api/products'
import { useAuth } from '../auth/authContext'
import { ProductCard } from '../components/ProductCard'

const PAGE_SIZE = 6

const SORT_OPTIONS = [
    {value: 'createdAt,desc', label: 'Newest first'},
    {value: 'price,asc', label: 'Price: low to high'},
    {value: 'price,desc', label: 'Price: high to low'},
    {value: 'name,asc', label: 'Name: A to Z'},
]

export function ProductsPage(){
    const {user} = useAuth()
    // [HOOK] searchParams: the current query string. setSearchParams: change it (adds a history entry).
    const [searchParams, setSearchParams] = useSearchParams()
    // --- Read the URL, with safe fallbacks (users can type anything in the address bar) ---

    // [VARIABLE] Number("abc") is NaN; "|| 0" turns NaN (and 0) into 0; Math.max stops negative pages.
    const page = Math.max(0, Number(searchParams.get('page')) || 0)

    // [VARIABLE] Accept the category only if it's one of the six real ones; anything else means "all".
    const rawCategory = searchParams.get('category')
    const category = PRODUCT_CATEGORIES.find((c) => c === rawCategory) ?? null

    // [VARIABLE] Same idea for sort: unknown values fall back to newest first.
    const rawSort = searchParams.get('sort')
    const sort = SORT_OPTIONS.find((o) => o.value === rawSort)?.value ?? 'createdAt,desc'

    // --- Fetch (or reuse from the cache) the products for exactly this page/category/sort ---
    // [HOOK] useQuery returns an object; we destructure the fields we need. [BG-CACHE 1]
    const { data, isPending, isError, error, isFetching, isPlaceholderData} = useQuery({
        // [KEY] Everything the result depends on MUST be in the key. A different key = a different cache entry.
        queryKey: ['products', 'list', {page, category, sort}],
        // [LAMBDA] How to fetch it. TanStack Query calls this when the key has no fresh data.
        queryFn: () => listProducts({page, size: PAGE_SIZE, sort, category}),
        // [OPTION] While the NEW key loads, keep returning the OLD key's data (no flash of "Loading...").
        placeholderData: keepPreviousData,
    })

    // [FUNCTION] Change some URL parameters, keeping the others. null = remove that parameter. [BG-URL 2]
    //   Record<string, string | null> = an object with any string keys whose values are a string or null.
    function updateParams(changes: Record<string, string | null>){
        // [LAMBDA] setSearchParams accepts a function of the PREVIOUS params (like setState(prev => ...)).
        setSearchParams((prev) => {
            const next =new URLSearchParams(prev)  // copy; never modify prev directly
            // [LOOP] Object.entries turns { page: '1' } into [['page', '1']].
            for (const [key, value] of Object.entries(changes)){
                if (value === null) next.delete(key)
                else next.set(key, value)
            }
            return next
        })
    }

    // [VARIABLE] Who may sell (mirrors the backend rule; the backend still enforces it with 403).
    const canSell = user?.role === 'DEVELOPER' || user?.role === 'ADMIN'

    return (
        <section>
            <div className="page-header">
                <h2>Marketplace</h2>
                {canSell && (
                    <Link className="button" to="/products/new">
                        Sell a product
                    </Link>
                )}
            </div>

            <div className="filters">
                <label className="field field--inline">
                    Category
                    {/* [CONTROLLED SELECT] value comes from the URL; changing it writes the URL.
              Changing the filter also resets to page 0 (page: null removes the parameter). */}
                    <select
                        value={category ?? ''}
                        onChange={(e) => updateParams({ category: e.target.value || null, page: null })}
                    >
                        <option value="">All categories</option>
                        {PRODUCT_CATEGORIES.map((c) => (
                            <option key={c} value={c}>
                                {CATEGORY_LABELS[c]}
                            </option>
                        ))}
                    </select>
                </label>

                <label className="field field--inline">
                    Sort by
                    <select value={sort} onChange={(e) => updateParams({ sort: e.target.value, page: null })}>
                        {SORT_OPTIONS.map((o) => (
                            <option key={o.value} value={o.value}>
                                {o.label}
                            </option>
                        ))}
                    </select>
                </label>

                {/* [CONDITIONAL] isFetching = a request is in flight (even in the background). */}
                {isFetching && <span className="muted">Updating...</span>}
            </div>

            {/* [CONDITIONAL CHAIN] Exactly one of these four shows. */}
            {isPending ? (
                // First load ever for this page: nothing cached, nothing to show yet.
                <p>Loading products...</p>
            ) : isError ? (
                <p className="error">Could not load products: {error.message}</p>
            ) : data.content.length === 0 ? (
                <p className="muted">No products found{category ? ` in ${CATEGORY_LABELS[category]}` : ''}.</p>
            ) : (
                <>
                    {/* [CSS CLASS] "is-stale" dims the old page while the new one loads. */}
                    <div className={isPlaceholderData ? 'grid is-stale' : 'grid'}>
                        {data.content.map((product) => (
                            <ProductCard key={product.id} product={product} />
                        ))}
                    </div>

                    <div className="pagination">
                        <button
                            className="button button--secondary"
                            type="button"
                            disabled={data.first}
                            onClick={() => updateParams({ page: String(page - 1) })}
                        >
                            Previous
                        </button>
                        {/* page is 0-based in the API; people count from 1. */}
                        <span>
              Page {data.page + 1} of {data.totalPages} · {data.totalElements} products
            </span>
                        <button
                            className="button button--secondary"
                            type="button"
                            // Also disabled while showing placeholder data, so you can't skip ahead
                            // based on an old page's "last" flag.
                            disabled={data.last || isPlaceholderData}
                            onClick={() => updateParams({ page: String(page + 1) })}
                        >
                            Next
                        </button>
                    </div>
                </>
            )}
        </section>
    )
}