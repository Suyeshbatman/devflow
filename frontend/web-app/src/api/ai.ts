import { ApiError, apiFetch, apiFetchWithHeaders, readRateLimit } from './client'
import type { RateLimitInfo } from './client'

// ---------------------------------------------------------------------------
// Code review: mirrors ReviewRequest / ReviewResult / ReviewResponse (Phase 4.2)
// ---------------------------------------------------------------------------

export type Severity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type IssueCategory = 'BUG' | 'SECURITY' | 'PERFORMANCE' | 'STYLE' | 'MAINTAINABILITY'

export type ReviewIssue = {
    line: number
    severity: Severity
    category: IssueCategory
    title: string
    explanation: string
    suggestion: string
}

export type ReviewResult = {
    summary: string
    score: number // 1 to 10
    issues: ReviewIssue[] // already sorted by the server: most severe first, then by line
}

export type ReviewRequest = {
    language: string
    code: string
    focus: string
}

export type ReviewResponse = {
    review: ReviewResult
    provider: string
    model: string // "cached" when the Redis result cache answered
    inputTokens: number
    outputTokens: number
    attempts: number // 0 = from cache, 1 = first try, 2 = repair retry needed
}

// ---------------------------------------------------------------------------
// PR summary: mirrors FileStat / PrSummaryResult / PrSummaryResponse (Phase 4.3)
// ---------------------------------------------------------------------------

export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH'

export type FileStat = {
    path: string
    status: 'ADDED' | 'MODIFIED' | 'DELETED' | 'RENAMED' | 'BINARY'
    additions: number
    deletions: number
}

export type PrSummaryResult = {
    summary: string
    riskLevel: RiskLevel
    riskReasons: string[]
    changes: string[]
    testingChecklist: string[]
}

export type PrSummaryResponse = {
    summary: PrSummaryResult // the AI's judgement
    files: FileStat[] // exact facts computed by Java
    totalAdditions: number
    totalDeletions: number
    provider: string
    model: string
    inputTokens: number
    outputTokens: number
    aiCalls: number
    chunked: boolean
}

export type PrSummaryRequest = {
    title: string
    diff: string
}

// ---------------------------------------------------------------------------
// Background jobs: mirrors AiJobResponse (Phase 4.5)
// ---------------------------------------------------------------------------

export type AiJobStatus = 'QUEUED' | 'RUNNING' | 'SUCCEEDED' | 'FAILED'

export type AiJob = {
    id: string
    type: string
    status: AiJobStatus
    createdAt: string
    startedAt: string | null
    finishedAt: string | null
    error: string | null // set when FAILED
    result: unknown // the embedded result JSON when SUCCEEDED; its shape depends on the job type
}

// [FUNCTION] Has the job reached an end state?
export function isFinished(status: AiJobStatus): boolean {
    return status === 'SUCCEEDED' || status === 'FAILED'
}

// ---------------------------------------------------------------------------
// Requests
// ---------------------------------------------------------------------------

// [TYPE] A GENERIC wrapper: the body plus the rate-limit info from the headers.
export type WithRateLimit<T> = {
    data: T
    rateLimit: RateLimitInfo | null
}

// [FUNCTION] POST /api/ai/review (synchronous, rate-limited).
export async function reviewCode(request: ReviewRequest): Promise<WithRateLimit<ReviewResponse>> {
    const { data, headers } = await apiFetchWithHeaders<ReviewResponse>('/api/ai/review', {
        method: 'POST',
        body: JSON.stringify(request),
    })
    return { data, rateLimit: readRateLimit(headers) }
}

// [FUNCTION] POST /api/ai/jobs/pr-summary → 202 Accepted + the QUEUED job (rate-limited).
export async function submitPrSummaryJob(request: PrSummaryRequest): Promise<WithRateLimit<AiJob>> {
    const { data, headers } = await apiFetchWithHeaders<AiJob>('/api/ai/jobs/pr-summary', {
        method: 'POST',
        body: JSON.stringify(request),
    })
    return { data, rateLimit: readRateLimit(headers) }
}

// [FUNCTION] GET /api/ai/jobs/{id}. Not rate-limited (polling must stay free). 404 = missing or not yours.
export function getAiJob(id: string): Promise<AiJob> {
    return apiFetch<AiJob>(`/api/ai/jobs/${encodeURIComponent(id)}`)
}

// ---------------------------------------------------------------------------
// Error messages
// ---------------------------------------------------------------------------

// [FUNCTION] One friendly sentence for any error from the AI endpoints (see Phase 4.1 and 4.4).
export function describeAiError(err: Error): string {
    if (!(err instanceof ApiError)) return 'Could not reach the server. Check your connection.'
    switch (err.status) {
        case 400:
            return err.message // e.g. "No 'diff --git' headers found..." (field errors are shown under the inputs)
        case 429: {
            const seconds = err.retryAfterSeconds
            // Math.ceil rounds UP: 61 seconds → 2 minutes, so we never tell people to retry too early.
            const minutes = seconds === null ? null : Math.max(1, Math.ceil(seconds / 60))
            return minutes === null
                ? "You've used all your AI requests for this hour."
                : `You've used all your AI requests for this hour. Try again in ${minutes} minute(s).`
        }
        case 502:
            return `The AI's answer could not be used (${err.message}). Please try again.`
        case 503:
            return 'The AI provider is busy right now. Please try again in a minute.'
        case 504:
            return 'The AI took too long to answer. Try a smaller input.'
        default:
            return err.status >= 500 ? 'The server is not available. Please try again.' : err.message
    }
}