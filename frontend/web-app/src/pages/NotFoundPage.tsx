import { Link } from 'react-router'

// [COMPONENT]
export function NotFoundPage() {
    return (
        <main className="login">
            <div className="login__form">
                <h1>Page not found</h1>
                <p className="login__subtitle">There is nothing at this address.</p>
                <Link className="button" to="/">
                    Go to the home page
                </Link>
            </div>
        </main>
    )
}