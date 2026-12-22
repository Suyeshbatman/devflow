type StatCardProps = {
    label: string
    value: string // already formatted by the caller ("$129.80", "12")
    hint?: string
}

// [COMPONENT]
export function StatCard({ label, value, hint }: StatCardProps) {
    return (
        <div className="stat-card">
            <span className="stat-card__label">{label}</span>
            <span className="stat-card__value">{value}</span>
            {hint && <span className="stat-card__hint">{hint}</span>}
        </div>
    )
}