// [TYPE] Props. "?" = optional. type defaults to "text" (see the destructuring below).
type TextFieldProps = {
    id: string
    label: string
    value: string
    onChange: (value: string) => void   // receives the new TEXT (not the raw event), which is simpler for callers
    type?: string                       // "text" | "email" | "password" ...
    error?: string                      // message to show under the input
    autoComplete?: string
}

// [COMPONENT]
// [DEFAULT VALUE] "type = 'text'" in the destructuring: used when the caller doesn't pass type.
export function TextField({ id, label, value, onChange, type = 'text', error, autoComplete }: TextFieldProps) {
    // [VARIABLE] A unique id for the error element, so the input can reference it.
    const errorId = `${id}-error`

    return (
        <label className="field" htmlFor={id}>
            {label}
            {/* [CONTROLLED INPUT]
          aria-invalid / aria-describedby: accessibility attributes read by screen readers.
          "undefined" makes React omit the attribute entirely. */}
            <input
                id={id}
                type={type}
                value={value}
                autoComplete={autoComplete}
                onChange={(e) => onChange(e.target.value)}
                className={error ? 'input--invalid' : undefined}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? errorId : undefined}
            />
            {/* [CONDITIONAL] The message only exists when there's an error. */}
            {error && (
                <span id={errorId} className="field__error">
          {error}
        </span>
            )}
        </label>
    )
}