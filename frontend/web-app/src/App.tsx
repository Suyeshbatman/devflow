// [IMPORT] useEffect: run code AFTER rendering (side effects such as fetching data).
import { useEffect, useState } from 'react'
import './App.css'
import { getMe, logout } from './api/auth'
import { getToken, setUnauthorizedHandler } from './api/client'
import type { UserResponse } from './api/types'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'

// [COMPONENT]
function App() {
    // [HOOK] LAZY initial state: passing a FUNCTION means React calls it only on the first render,
    //        not on every re-render. Logged in = a non-expired token exists (so refreshing the page keeps you in).
    const [loggedIn, setLoggedIn] = useState(() => getToken() !== null)
    // [HOOK] The profile from /api/users/me (null until it has loaded).
    const [user, setUser] = useState<UserResponse | null>(null)
    // [HOOK] A message if loading the profile failed for a reason other than 401.
    const [profileError, setProfileError] = useState<string | null>(null)

    // [EFFECT] Register the "session ended" handler once.
    //   The empty dependency array [] means: run after the FIRST render only.
    //   The function we RETURN is the "cleanup": React runs it when the component goes away. [BG-EFFECT 4]
    useEffect(() => {
        setUnauthorizedHandler(() => {
            setLoggedIn(false)
            setUser(null)
        })
        return () => setUnauthorizedHandler(null)
    }, [])

    // [EFFECT] Load the profile whenever we become logged in.
    //   [loggedIn] = re-run this effect whenever "loggedIn" changes.
    useEffect(() => {
        // [IF] Nothing to load when logged out.
        if (!loggedIn) return

        // [VARIABLE] Guards against setting state after this effect was cleaned up
        //            (e.g. you logged out while the request was still running).
        let cancelled = false

        // [PROMISE] .then runs on success, .catch on failure. Same idea as await, written as callbacks.
        getMe()
            .then((me) => {
                if (!cancelled) setUser(me)
            })
            .catch((err: unknown) => {
                // A 401 is already handled by the client (it logs us out). Show anything else.
                if (!cancelled && !(err instanceof Error && err.name === 'ApiError' && (err as { status?: number }).status === 401)) {
                    setProfileError('Could not load your profile.')
                }
            })

        // [CLEANUP] Runs before the next effect run, or when App unmounts.
        return () => {
            cancelled = true
        }
    }, [loggedIn])

    // [FUNCTION] Log out: forget the token and reset state, which re-renders to the login page.
    function handleLogout() {
        logout()
        setUser(null)
        setProfileError(null)
        setLoggedIn(false)
    }

    // [IF] Early return: not logged in means show only the login page.
    if (!loggedIn) {
        return <LoginPage onLoggedIn={() => setLoggedIn(true)} />
    }

    return (
        <main className="app">
            <header className="topbar">
                <div>
                    <h1>DevFlow</h1>
                    {/* [CONDITIONAL] Three possible states: error, loaded, or still loading. */}
                    {profileError ? (
                        <p className="error">{profileError}</p>
                    ) : user ? (
                        <p>
                            Signed in as <strong>{user.fullName}</strong> ({user.email}) · {user.role}
                        </p>
                    ) : (
                        <p>Loading your profile...</p>
                    )}
                </div>
                <button className="button button--secondary" type="button" onClick={handleLogout}>
                    Log out
                </button>
            </header>

            <HomePage />
        </main>
    )
}

export default App