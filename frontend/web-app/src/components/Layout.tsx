// [IMPORT] NavLink: like Link, but knows whether it points at the current URL (for highlighting).
import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/authContext'
import { useCart } from '../cart/cartContext'
import { NotificationBell } from './NotificationBell'
import { Toaster } from './Toaster'

// [FUNCTION] NavLink accepts a FUNCTION for className, called with { isActive }.
//            Defined once and reused for every link.
function navClass({ isActive }: { isActive: boolean }): string {
    return isActive ? 'nav__link nav__link--active' : 'nav__link'
}

// [COMPONENT]
export function Layout() {
    // [HOOK] Read just the parts of the context we need.
    const { user, profileError, logout } = useAuth()
    // [HOOK] The number of units in the cart; the top bar re-renders whenever the cart changes.
    const { count } = useCart()

    return (
        <div className="app">
            <header className="topbar">
                <div className="topbar__left">
                    <span className="brand">DevFlow</span>
                    {/* [JSX] <nav> = a semantic element for navigation links. */}
                    <nav className="nav">
                        {/* [LINK] to="/" plus "end" = active ONLY on exactly "/", not on every path starting with "/". */}
                        <NavLink to="/" end className={navClass}>
                            Home
                        </NavLink>
                        {/* No "end": stays highlighted on /products/new and /products/<id> too. */}
                        <NavLink to="/products" className={navClass}>
                            Marketplace
                        </NavLink>
                        <NavLink to="/orders" className={navClass}>
                            My orders
                        </NavLink>
                        <NavLink to="/ai" className={navClass}>
                            AI tools
                        </NavLink>
                        {/* [CONDITIONAL] VIEWERs can't sell, so there's nothing for them on this page. */}
                        {(user?.role === 'DEVELOPER' || user?.role === 'ADMIN') && (
                            <NavLink to="/sales" className={navClass}>
                                My sales
                            </NavLink>
                        )}
                        <NavLink to="/cart" className={navClass}>
                            {/* Show the count only when there's something in the cart. */}
                            Cart{count > 0 ? ` (${count})` : ''}
                        </NavLink>
                        <NavLink to="/profile" className={navClass}>
                            Profile
                        </NavLink>
                    </nav>
                </div>

                <div className="topbar__right">
                    <NotificationBell />
                    {/* [CONDITIONAL] "??" = if profileError is null, show the name (or a placeholder). */}
                    <span className="topbar__user">{profileError ?? user?.fullName ?? 'Loading...'}</span>
                    {/* [EVENT] Logging out changes the context: RequireAuth re-renders and redirects to /login. */}
                    <button className="button button--secondary" type="button" onClick={logout}>
                        Log out
                    </button>
                </div>
            </header>

            {/* [OUTLET] The matched child page (Home, Profile...) renders here. */}
            <main className="content">
                <Outlet />
            </main>
            <Toaster />
        </div>
    )
}