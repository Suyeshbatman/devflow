// [IMPORT] Navigate: a component that redirects when rendered. Outlet: where child routes render.
//          useLocation: the current URL (pathname, search, state).
import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './authContext'

// [COMPONENT]
export function RequireAuth() {
    const { loggedIn } = useAuth()
    const location = useLocation()

    // [IF] Not logged in: redirect.
    //   replace = REPLACE the current history entry instead of adding one, so the Back button
    //             doesn't bounce you back to the protected page (which would redirect again).
    //   state   = invisible data attached to this navigation. We store the full path we came from,
    //             e.g. "/profile" (pathname) plus any "?a=b" (search).
    if (!loggedIn) {
        return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
    }

    // [JSX] Logged in: render whichever child route matched.
    return <Outlet />
}