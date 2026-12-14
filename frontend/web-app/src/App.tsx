// [IMPORT] useState: the React hook that gives a component memory between renders.
import { useState } from 'react'
// [IMPORT] Styles for this page (replaced in File 4).
import './App.css'
// [IMPORT] A named import (with braces) of the component we just wrote.
import { ServiceCard } from './components/ServiceCard'
// [IMPORT] "import type" brings in ONLY a type. Our tsconfig requires this form for type-only
//          imports, because types disappear completely when TypeScript becomes JavaScript.
import type { ServiceInfo } from './components/ServiceCard'

// [CONSTANT] Static data for now, defined OUTSIDE the component so it isn't rebuilt on every render.
//            ServiceInfo[] = "an array of ServiceInfo". TypeScript checks every object below.
//            Later steps replace hard-coded data like this with data fetched from the gateway.
const SERVICES: ServiceInfo[] = [
  { name: 'api-gateway', port: 8088, description: 'Single entry point: checks JWTs and routes requests.', phase: 1 },
  { name: 'user-service', port: 8081, description: 'Registration, login and JWT issuing.', phase: 1 },
  { name: 'marketplace-service', port: 8082, description: 'Products, orders and the GraphQL API.', phase: 2 },
  { name: 'analytics-service', port: 8083, description: 'Consumes order events and builds sales stats.', phase: 3 },
  { name: 'notification-service', port: 8084, description: 'Pushes live alerts over WebSockets.', phase: 3 },
  { name: 'ai-service', port: 8085, description: 'AI code review and PR summaries.', phase: 4 },
]

// [COMPONENT] The root component of the whole app.
function App() {
  // [HOOK] useState<string | null>(null):
  //   - the initial value is null (nothing selected)
  //   - <string | null> = the state holds a service name OR null (a "union type")
  //   - it returns a pair: the current value, and a function to change it
  // [DESTRUCTURING] [selected, setSelected] unpacks that pair into two variables.
  const [selected, setSelected] = useState<string | null>(null)

  // [FUNCTION] Click handler passed down to every card.
  //   setSelected(prev => ...) is a "functional update": React gives us the latest value
  //   as "prev". Clicking the selected card again deselects it (null).
  // [BG-RENDER 1] Calling setSelected does NOT change the variable immediately: it schedules a re-render.
  function handleSelect(name: string) {
    setSelected((prev) => (prev === name ? null : name))
  }

  // [VARIABLE] Derived data: computed from state on every render instead of stored separately.
  //            .find returns the first matching element, or undefined if none matches.
  const current = SERVICES.find((s) => s.name === selected)

  return (
      // [JSX] <main> and <header> are semantic HTML elements (better for screen readers than plain divs).
      <main className="app">
        <header className="app__header">
          <h1>DevFlow12</h1>
          {/* [JSX] Any JS expression works inside {}: here, the array's length. */}
          <p>Developer platform: {SERVICES.length} services behind one gateway.</p>
        </header>

        <section className="grid">
          {/* [LIST] .map turns each data object into a <ServiceCard> element.
            [KEY] key={...} is REQUIRED on list items: a unique, stable id that lets React
                  tell which item is which when the list changes. Names are unique, so we use them.
            [PROPS] We pass the data, a boolean, and our handler function down to each card. */}
          {SERVICES.map((service) => (
              <ServiceCard
                  key={service.name}
                  service={service}
                  selected={service.name === selected}
                  onSelect={handleSelect}
              />
          ))}
        </section>

        {/* [CONDITIONAL] A ternary inside JSX: show one text or the other depending on state.
          `...${...}...` is a JavaScript template string, like "...{$var}..." in PHP. */}
        <p className="app__footer">
          {current
              ? `Selected: ${current.name}, running on http://localhost:${current.port}`
              : 'Click a service to select it.'}
        </p>
      </main>
  )
}

// [EXPORT] "export default" = this file's main export; main.tsx imports it as "App".
export default App