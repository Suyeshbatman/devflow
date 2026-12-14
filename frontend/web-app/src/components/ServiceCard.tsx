// [TYPE] A TypeScript type describing one service's data, like a Java record with only fields.
// [EXPORT] "export" lets other files import it (here: App.tsx).
export type ServiceInfo = {
    name: string        // [FIELD] e.g. "user-service"
    port: number        // [FIELD] e.g. 8081
    description: string // [FIELD] one-line summary
    phase: number       // [FIELD] which build phase added it
}

// [TYPE] The props this component accepts. Only used in this file, so no export.
type ServiceCardProps = {
    service: ServiceInfo              // [PROP] the data to show
    selected: boolean                 // [PROP] true = draw the highlighted style
    onSelect: (name: string) => void  // [PROP] a FUNCTION from the parent: takes a name, returns nothing
}

// [COMPONENT] A component is just a function that returns JSX. Names MUST start with a capital letter,
//             which is how React tells your components apart from HTML tags like <button>.
// [DESTRUCTURING] ({ service, selected, onSelect }: ServiceCardProps) unpacks the props object
//                 into three variables, and the ": ServiceCardProps" part types them.
export function ServiceCard({ service, selected, onSelect }: ServiceCardProps) {
    // [RETURN] What this component draws. Parentheses let the JSX span several lines.
    return (
        // [JSX] A real <button>: clickable with mouse AND keyboard, which is better for accessibility than a div.
        //   className = HTML's "class" attribute (renamed because "class" is a reserved word in JavaScript).
        //   The ternary picks the CSS classes: add "card--selected" when this card is selected.
        // [LAMBDA] onClick receives an arrow function. React calls it on click,
        //          and it calls the parent's onSelect with this card's name. [BG-BROWSER 2]
        <button
            type="button"
            className={selected ? 'card card--selected' : 'card'}
            onClick={() => onSelect(service.name)}
        >
            {/* [JSX] Comments inside JSX need this {/* ... *\/} form. {expr} inserts a JS value as text. */}
            <h3>{service.name}</h3>
            <p>{service.description}</p>
            {/* [JSX] Mixing fixed text and values; React escapes values automatically (no XSS from data). */}
            <span className="card__meta">
        Port {service.port} · Phase {service.phase}
      </span>
        </button>
    )
}