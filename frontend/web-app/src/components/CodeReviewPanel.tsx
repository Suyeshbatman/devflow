import { useState } from 'react'
import type { FormEvent } from 'react'
import { useMutation } from '@tanstack/react-query'
import { describeAiError, reviewCode } from '../api/ai'
import type { Severity } from '../api/ai'
import { ApiError, getFieldErrors, readRateLimit } from '../api/client'
import type { RateLimitInfo } from '../api/client'

// [CONSTANT] Languages offered in the dropdown (the backend accepts any text up to 30 characters).
const LANGUAGES = ['java', 'typescript', 'javascript', 'python', 'go', 'csharp', 'sql', 'other']

// [CONSTANT] Most severe first: used to pick each line's "worst" severity.
const SEVERITY_RANK: Record<Severity, number> = { LOW: 1, MEDIUM: 2, HIGH: 3, CRITICAL: 4 }

// [CONSTANT] The Phase 4.2 sample: 6 known problems on known lines. A template string keeps the line breaks.
const SAMPLE_CODE = `public class UserDao {
    private String password = "admin123";

    public User find(Connection conn, String name) throws Exception {
        // TODO add caching
        String sql = "SELECT * FROM users WHERE name = '" + name + "'";
        try {
            ResultSet rs = conn.createStatement().executeQuery(sql);
            if (rs.next() && rs.getString("role") == "ADMIN") {
                System.out.println("admin found");
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}`

type CodeReviewPanelProps = {
    // [CALLBACK PROP] Report fresh rate-limit numbers UP to the page (which owns the badge).
    onRateLimit: (info: RateLimitInfo) => void
}

// [COMPONENT]
export function CodeReviewPanel({ onRateLimit }: CodeReviewPanelProps) {
    const [language, setLanguage] = useState('java')
    const [focus, setFocus] = useState('')
    const [code, setCode] = useState('')
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    // [HOOK] The line picked by clicking an issue (null = none).
    const [selectedLine, setSelectedLine] = useState<number | null>(null)

    const mutation = useMutation({
        mutationFn: reviewCode,
        onSuccess: ({ rateLimit }) => {
            if (rateLimit) onRateLimit(rateLimit) // [CALLBACK] event goes UP
            setSelectedLine(null)
        },
        onError: (err) => {
            if (err instanceof ApiError) {
                // A 429 also carries the headers (remaining 0), so the badge updates.
                const info = readRateLimit(err.headers)
                if (info) onRateLimit(info)
                if (err.status === 400) setFieldErrors(getFieldErrors(err))
            }
        },
    })

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        setFieldErrors({})
        mutation.mutate({ language, code, focus })
    }

    // [FUNCTION] Select a line and scroll it into view. Touching the DOM is fine in an EVENT HANDLER
    //   (not during render). scrollIntoView is a browser method on every element.
    function showLine(line: number) {
        setSelectedLine(line)
        document.getElementById(`code-line-${line}`)?.scrollIntoView({ block: 'center', behavior: 'smooth' })
    }

    // --- Derived data for the result (recomputed on each render) ---

    const response = mutation.data?.data
    // [VARIABLE] The code that was ACTUALLY reviewed: the arguments of the last mutate() call.
    const reviewedCode = mutation.variables?.code ?? ''
    // [VARIABLE] Split the same way as the backend's "\R": \r\n, \r or \n.
    const lines = reviewedCode.split(/\r\n|\r|\n/)

    // [VARIABLE] A Map: line number → the most severe issue on that line.
    const worstByLine = new Map<number, Severity>()
    for (const issue of response?.review.issues ?? []) {
        const current = worstByLine.get(issue.line)
        if (current === undefined || SEVERITY_RANK[issue.severity] > SEVERITY_RANK[current]) {
            worstByLine.set(issue.line, issue.severity)
        }
    }

    // [VARIABLE] How the answer was produced.
    const meta = response
        ? response.attempts === 0
            ? 'From cache: identical code was reviewed recently, so no AI call and no cost.'
            : `${response.provider} · ${response.model} · ${response.inputTokens} in / ${response.outputTokens} out tokens · ${response.attempts} attempt(s)`
        : ''

    const score = response?.review.score ?? 0
    const scoreClass = score >= 8 ? 'score score--good' : score >= 5 ? 'score score--ok' : 'score score--bad'

    return (
        <div className="ai-panel">
            <form className="form" onSubmit={handleSubmit} noValidate>
                <div className="form-row">
                    <label className="field field--inline" htmlFor="language">
                        Language
                        <select id="language" value={language} onChange={(e) => setLanguage(e.target.value)}>
                            {LANGUAGES.map((l) => (
                                <option key={l} value={l}>
                                    {l}
                                </option>
                            ))}
                        </select>
                        {fieldErrors.language && <span className="field__error">{fieldErrors.language}</span>}
                    </label>

                    <label className="field field--grow" htmlFor="focus">
                        Focus (optional)
                        <input
                            id="focus"
                            value={focus}
                            placeholder="e.g. security, performance"
                            onChange={(e) => setFocus(e.target.value)}
                        />
                        {fieldErrors.focus && <span className="field__error">{fieldErrors.focus}</span>}
                    </label>
                </div>

                <label className="field" htmlFor="code">
                    Code ({code.length.toLocaleString()} / 20,000 characters)
                    {/* spellCheck={false}: no red squiggles under code. */}
                    <textarea
                        id="code"
                        className={fieldErrors.code ? 'code-input input--invalid' : 'code-input'}
                        rows={14}
                        spellCheck={false}
                        value={code}
                        onChange={(e) => setCode(e.target.value)}
                    />
                    {fieldErrors.code && <span className="field__error">{fieldErrors.code}</span>}
                </label>

                <div className="form-actions">
                    <button className="button button--secondary" type="button" onClick={() => setCode(SAMPLE_CODE)}>
                        Load example
                    </button>
                    <button className="button" type="submit" disabled={mutation.isPending}>
                        {mutation.isPending ? 'Reviewing...' : 'Review code'}
                    </button>
                </div>
            </form>

            {/* A 400's general message is replaced by the field messages above. */}
            {mutation.error && !(mutation.error instanceof ApiError && mutation.error.status === 400) && (
                <p className="error" role="alert">
                    {describeAiError(mutation.error)}
                </p>
            )}

            {response && (
                <div className="review">
                    <div className="review__header">
                        <span className={scoreClass}>{score}/10</span>
                        <div>
                            <p className="review__summary">{response.review.summary}</p>
                            <small className="muted">{meta}</small>
                        </div>
                    </div>

                    <div className="review__body">
                        {/* [LIST] The reviewed code, one <li> per line. */}
                        <ol className="code-view">
                            {lines.map((text, index) => {
                                const n = index + 1
                                const severity = worstByLine.get(n)
                                const classes = ['code-view__line']
                                if (severity) classes.push(`sev-bg--${severity.toLowerCase()}`)
                                if (n === selectedLine) classes.push('code-view__line--selected')
                                return (
                                    <li key={n} id={`code-line-${n}`} className={classes.join(' ')}>
                                        <span className="code-view__num">{n}</span>
                                        {/* An empty line still needs some content to keep its height. */}
                                        <code>{text === '' ? ' ' : text}</code>
                                    </li>
                                )
                            })}
                        </ol>

                        <div>
                            <h3 className="issue-list__title">
                                {response.review.issues.length === 0 ? 'No issues found' : `${response.review.issues.length} issue(s)`}
                            </h3>
                            <ul className="issue-list">
                                {/* [KEY] The index is acceptable here: this list is replaced as a whole, never reordered or edited. */}
                                {response.review.issues.map((issue, index) => (
                                    <li key={index}>
                                        <button
                                            type="button"
                                            className={issue.line === selectedLine ? 'issue issue--selected' : 'issue'}
                                            onClick={() => showLine(issue.line)}
                                        >
                                            <span className={`sev sev--${issue.severity.toLowerCase()}`}>{issue.severity}</span>
                                            <span className="muted">
                        {' '}
                                                Line {issue.line} · {issue.category}
                      </span>
                                            <strong className="issue__title">{issue.title}</strong>
                                            <span className="issue__text">{issue.explanation}</span>
                                            <span className="issue__text">
                        <em>Fix:</em> {issue.suggestion}
                      </span>
                                        </button>
                                    </li>
                                ))}
                            </ul>
                        </div>
                    </div>
                </div>
            )}
        </div>
    )
}