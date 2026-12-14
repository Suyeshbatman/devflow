import { useState } from 'react'
import { ServiceCard } from '../components/ServiceCard'
import type { ServiceInfo } from '../components/ServiceCard'

// [CONSTANT] Same static data as in 6.1.
const SERVICES: ServiceInfo[] = [
    { name: 'api-gateway', port: 8088, description: 'Single entry point: checks JWTs and routes requests.', phase: 1 },
    { name: 'user-service', port: 8081, description: 'Registration, login and JWT issuing.', phase: 1 },
    { name: 'marketplace-service', port: 8082, description: 'Products, orders and the GraphQL API.', phase: 2 },
    { name: 'analytics-service', port: 8083, description: 'Consumes order events and builds sales stats.', phase: 3 },
    { name: 'notification-service', port: 8084, description: 'Pushes live alerts over WebSockets.', phase: 3 },
    { name: 'ai-service', port: 8085, description: 'AI code review and PR summaries.', phase: 4 },
]

// [COMPONENT]
export function HomePage() {
    // [HOOK] Which card is selected (null = none).
    const [selected, setSelected] = useState<string | null>(null)

    // [FUNCTION] Toggle selection with a functional update.
    function handleSelect(name: string) {
        setSelected((prev) => (prev === name ? null : name))
    }

    // [VARIABLE] Derived from state on each render.
    const current = SERVICES.find((s) => s.name === selected)

    return (
        <>
            {/* [FRAGMENT] <>...</> groups elements without adding an extra element to the page. */}
            <section className="grid">
                {SERVICES.map((service) => (
                    <ServiceCard
                        key={service.name}
                        service={service}
                        selected={service.name === selected}
                        onSelect={handleSelect}
                    />
                ))}
            </section>
            <p className="app__footer">
                {current
                    ? `Selected: ${current.name}, running on http://localhost:${current.port}`
                    : 'Click a service to select it.'}
            </p>
        </>
    )
}