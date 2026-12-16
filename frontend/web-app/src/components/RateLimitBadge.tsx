import type { RateLimitInfo } from '../api/client'

type RateLimitBadgeProps = {
    info: RateLimitInfo | null
}

// [COMPONENT] Pure display: data in through props, nothing changes here.
export function RateLimitBadge({ info }: RateLimitBadgeProps) {
    if (info === null) {
        return <span className="muted">AI requests are limited per hour.</span>
    }
    const low = info.remaining <= 3
    return (
        <span className={low ? 'badge badge--warn' : 'badge'}>
      {info.remaining} of {info.limit} AI requests left this hour
    </span>
    )
}