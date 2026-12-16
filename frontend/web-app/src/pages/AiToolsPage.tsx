import { useState } from 'react'
import { useSearchParams } from 'react-router'
import type { RateLimitInfo } from '../api/client'
import { CodeReviewPanel } from '../components/CodeReviewPanel'
import { PrSummaryPanel } from '../components/PrSummaryPanel'
import { RateLimitBadge } from '../components/RateLimitBadge'

// [COMPONENT]
export function AiToolsPage() {
    const [searchParams, setSearchParams] = useSearchParams()
    // [VARIABLE]s from the URL: which tab, and which job to show.
    const tool = searchParams.get('tool') === 'pr' ? 'pr' : 'review'
    const jobId = searchParams.get('job')

    // [HOOK] Owned HERE because both tabs report it and the header shows it.
    const [rateLimit, setRateLimit] = useState<RateLimitInfo | null>(null)

    return (
        <section>
            <div className="page-header">
                <h2>AI tools</h2>
                <RateLimitBadge info={rateLimit} />
            </div>

            {/* role="tablist"/"tab" + aria-selected tell screen readers these buttons switch views. */}
            <div className="tabs" role="tablist">
                <button
                    type="button"
                    role="tab"
                    aria-selected={tool === 'review'}
                    className={tool === 'review' ? 'tab tab--active' : 'tab'}
                    onClick={() => setSearchParams({})}
                >
                    Code review
                </button>
                <button
                    type="button"
                    role="tab"
                    aria-selected={tool === 'pr'}
                    className={tool === 'pr' ? 'tab tab--active' : 'tab'}
                    // Keep the job id when switching back, so the last job is still shown.
                    onClick={() => setSearchParams(jobId ? { tool: 'pr', job: jobId } : { tool: 'pr' })}
                >
                    PR summary
                </button>
            </div>

            {/* [CONDITIONAL] Only the active tab is mounted: switching tabs resets the other tab's form. */}
            {tool === 'review' ? (
                <CodeReviewPanel onRateLimit={setRateLimit} />
            ) : (
                <PrSummaryPanel
                    jobId={jobId}
                    onJobStarted={(id) => setSearchParams({ tool: 'pr', job: id })}
                    onRateLimit={setRateLimit}
                />
            )}
        </section>
    )
}