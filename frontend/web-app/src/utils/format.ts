// [CONSTANT] Created ONCE and reused: building a formatter is relatively expensive.
//   'en-US' + USD = "$1,234.50". The backend stores USD (Phase 2 decision).
const priceFormatter = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })

// [FUNCTION] 19.9 → "$19.90", 0 → "$0.00"
export function formatPrice(price: number): string {
    return priceFormatter.format(price)
}

// [FUNCTION] "2026-12-15T18:53:42Z" → "Dec 15, 2026" (in the user's own locale and time zone).
//   undefined = "use the browser's locale".
export function formatDate(iso: string): string {
    return new Date(iso).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })
}

// [FUNCTION] "2026-12-15T18:53:42Z" → "Dec 15, 2026, 12:53 PM" (date AND time, in your time zone).
export function formatDateTime(iso: string): string {
    return new Date(iso).toLocaleString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: 'numeric',
        minute: '2-digit',
    })
}

// [CONSTANT] "compact" notation: 1234 → "$1.2K", 2500000 → "$2.5M".
const compactPriceFormatter = new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
    notation: 'compact',
    maximumFractionDigits: 1,
})

// [FUNCTION] For axis ticks; exact values still appear in tooltips and tables.
export function formatCompactPrice(price: number): string {
    return compactPriceFormatter.format(price)
}