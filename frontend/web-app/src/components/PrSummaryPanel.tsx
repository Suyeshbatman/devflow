import { useState } from 'react'
import type { FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { describeAiError, getAiJob, isFinished, submitPrSummaryJob } from '../api/ai'
import type { AiJob, AiJobStatus, PrSummaryResponse } from '../api/ai'
import { ApiError, getFieldErrors, readRateLimit } from '../api/client'
import type { RateLimitInfo } from '../api/client'
import { formatDateTime } from '../utils/format'

// [CONSTANT] The fallback polling interval while a job is unfinished.
const POLL_MS = 5000
const MAX_DIFF_CHARS = 100_000

type PrSummaryPanelProps = {
    jobId: string | null                      // [PROP] which job to show (comes from the URL)
    onJobStarted: (jobId: string) => void     // [CALLBACK PROP] "I started a job, remember its id"
    onRateLimit: (info: RateLimitInfo) => void
}

// [COMPONENT]
export function PrSummaryPanel({ jobId, onJobStarted, onRateLimit }: PrSummaryPanelProps) {
    const queryClient = useQueryClient()
    const [title, setTitle] = useState('')
    const [diff, setDiff] = useState('')
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})

    // [HOOK] Submitting the job. [BG-JOB 4]
    const submit = useMutation({
        mutationFn: submitPrSummaryJob,
        onSuccess: ({ data: job, rateLimit }) => {
            if (rateLimit) onRateLimit(rateLimit)
            // [CALL] We already have the QUEUED job from the 202, so seed the cache (no extra request).
            queryClient.setQueryData(['ai', 'jobs', job.id], job)
            onJobStarted(job.id) // the page puts it into the URL, and passes it back as the jobId prop
        },
        onError: (err) => {
            if (err instanceof ApiError) {
                const info = readRateLimit(err.headers)
                if (info) onRateLimit(info)
                if (err.status === 400) setFieldErrors(getFieldErrors(err))
            }
        },
    })

    // [HOOK] Watching the job. [BG-POLL 1] [BG-PUSH 2]
    const jobQuery = useQuery({
        // Starts with ['ai', 'jobs'], so the AI_JOB notification's invalidation (6.6) refetches it immediately.
        queryKey: ['ai', 'jobs', jobId],
        queryFn: () => getAiJob(jobId ?? ''),
        // [OPTION] No job id = no request at all.
        enabled: jobId !== null,
        // [OPTION] A FUNCTION: called after each fetch with the query; returns the next delay, or false to stop.
        refetchInterval: (query) => {
            const status = query.state.data?.status
            return status !== undefined && isFinished(status) ? false : POLL_MS
        },
    })

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setFieldErrors({})
        submit.mutate({ title, diff })
    }

    return (
        <div className="ai-panel">
            <form className="form" onSubmit={handleSubmit} noValidate>
                <label className="field" htmlFor="pr-title">
                    Title (optional)
                    <input id="pr-title" value={title} onChange={(e) => setTitle(e.target.value)} />
                    {fieldErrors.title && <span className="field__error">{fieldErrors.title}</span>}
                </label>

                <label className="field" htmlFor="pr-diff">
                    Diff ({diff.length.toLocaleString()} / {MAX_DIFF_CHARS.toLocaleString()} characters)
                    <textarea
                        id="pr-diff"
                        className={fieldErrors.diff ? 'code-input input--invalid' : 'code-input'}
                        rows={12}
                        spellCheck={false}
                        placeholder="diff --git a/... b/..."
                        value={diff}
                        onChange={(e) => setDiff(e.target.value)}
                    />
                    {fieldErrors.diff && <span className="field__error">{fieldErrors.diff}</span>}
                </label>
                <p className="muted hint">
                    Tip: copy your last commit's diff with <code>git diff HEAD~1 HEAD | Set-Clipboard</code>, then paste it here.
                </p>

                <div className="form-actions">
                    <button className="button" type="submit" disabled={submit.isPending}>
                        {submit.isPending ? 'Submitting...' : 'Summarize in the background'}
                    </button>
                </div>
            </form>

            {submit.error && !(submit.error instanceof ApiError && submit.error.status === 400 && Object.keys(fieldErrors).length > 0) && (
                <p className="error" role="alert">
                    {describeAiError(submit.error)}
                </p>
            )}

            {jobId !== null && (
                <section className="job">
                    {jobQuery.isPending ? (
                        <p>Loading job...</p>
                    ) : jobQuery.isError ? (
                        <p className="error">
                            {jobQuery.error instanceof ApiError && jobQuery.error.status === 404
                                ? 'This job does not exist or is not yours.'
                                : describeAiError(jobQuery.error)}
                        </p>
                    ) : (
                        <JobView job={jobQuery.data} isRefreshing={jobQuery.isFetching} />
                    )}
                </section>
            )}
        </div>
    )
}

// [CONSTANT] The three visible steps of a job's life.
const STEPS: { key: AiJobStatus | 'DONE'; label: string }[] = [
    { key: 'QUEUED', label: 'Queued' },
    { key: 'RUNNING', label: 'Running' },
    { key: 'DONE', label: 'Done' },
]

// [FUNCTION] Which step index a status corresponds to (SUCCEEDED and FAILED are both "Done").
function stepIndex(status: AiJobStatus): number {
    return status === 'QUEUED' ? 0 : status === 'RUNNING' ? 1 : 2
}

// [COMPONENT] Not exported: one job's progress and result.
function JobView({ job, isRefreshing }: { job: AiJob; isRefreshing: boolean }) {
    const current = stepIndex(job.status)

    return (
        <>
            <div className="job__header">
                <h3>Job {job.id.slice(0, 8)}</h3>
                <small className="muted">
                    Submitted {formatDateTime(job.createdAt)}
                    {job.finishedAt && ` · finished ${formatDateTime(job.finishedAt)}`}
                    {!isFinished(job.status) && isRefreshing && ' · checking...'}
                </small>
            </div>

            {/* [LIST] Steps before the current one are "done", the current one is "active". */}
            <ol className="steps">
                {STEPS.map((step, index) => (
                    <li
                        key={step.key}
                        className={index < current ? 'steps__item steps__item--done' : index === current ? 'steps__item steps__item--active' : 'steps__item'}
                    >
                        {step.label}
                    </li>
                ))}
            </ol>

            {job.status === 'FAILED' && <p className="error">The job failed: {job.error ?? 'unknown error'}</p>}

            {/* [CAST] We only start PR-summary jobs on this tab, so the result has that shape. */}
            {job.status === 'SUCCEEDED' && job.result !== null && <PrSummaryView result={job.result as PrSummaryResponse} />}

            {!isFinished(job.status) && (
                <p className="muted">You can leave this page: you'll get a notification when the summary is ready.</p>
            )}
        </>
    )
}

// [COMPONENT] Not exported: the finished summary.
function PrSummaryView({ result }: { result: PrSummaryResponse }) {
    const s = result.summary
    return (
        <div className="pr-summary">
            <div className="pr-summary__risk">
                <span className={`risk risk--${s.riskLevel.toLowerCase()}`}>{s.riskLevel} risk</span>
                <span className="muted">
          {result.files.length} file(s) · <span className="plus">+{result.totalAdditions}</span>{' '}
                    <span className="minus">-{result.totalDeletions}</span>
        </span>
            </div>
            <p>{s.summary}</p>

            <div className="pr-summary__columns">
                <div>
                    <h4>Why this risk level</h4>
                    <ul>
                        {s.riskReasons.map((r) => (
                            <li key={r}>{r}</li>
                        ))}
                    </ul>
                    <h4>Main changes</h4>
                    <ul>
                        {s.changes.map((c) => (
                            <li key={c}>{c}</li>
                        ))}
                    </ul>
                </div>
                <div>
                    <h4>Testing checklist</h4>
                    {/* Checkboxes for the reviewer's own use; their state isn't saved anywhere. */}
                    <ul className="checklist">
                        {s.testingChecklist.map((item) => (
                            <li key={item}>
                                <label>
                                    <input type="checkbox" /> {item}
                                </label>
                            </li>
                        ))}
                    </ul>
                </div>
            </div>

            <h4>Files (exact counts, computed by the server)</h4>
            <table className="table">
                <thead>
                <tr>
                    <th>File</th>
                    <th>Status</th>
                    <th className="num">Added</th>
                    <th className="num">Removed</th>
                </tr>
                </thead>
                <tbody>
                {result.files.map((f) => (
                    <tr key={f.path}>
                        <td className="mono">{f.path}</td>
                        <td>{f.status}</td>
                        <td className="num plus">+{f.additions}</td>
                        <td className="num minus">-{f.deletions}</td>
                    </tr>
                ))}
                </tbody>
            </table>

            <small className="muted">
                {result.provider} · {result.model} · {result.aiCalls} AI call(s)
                {result.chunked && ' (large diff: summarized in parts, then combined)'} · {result.inputTokens} in /{' '}
                {result.outputTokens} out tokens
            </small>
        </div>
    )
}