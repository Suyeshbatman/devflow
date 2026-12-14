import { useAuth } from '../auth/authContext'

// [COMPONENT]
export function ProfilePage() {
  const { user, profileError } = useAuth()

  // [IF] Early returns for the not-ready states.
  if (profileError) return <p className="error">{profileError}</p>
  if (!user) return <p>Loading your profile...</p>

  return (
    <section className="panel">
      <h2>My profile</h2>
      {/* [JSX] <dl> = description list, <dt> = term (label), <dd> = description (value). */}
      <dl className="details">
        <dt>Full name</dt>
        <dd>{user.fullName}</dd>

        <dt>Email</dt>
        <dd>{user.email}</dd>

        <dt>Role</dt>
        <dd>{user.role}</dd>

        <dt>Status</dt>
        <dd>{user.enabled ? 'Active' : 'Disabled'}</dd>

        <dt>Member since</dt>
        {/* [CALL] new Date(isoString) parses the Instant; toLocaleDateString formats it for your locale (e.g. 12/14/2026). */}
        <dd>{new Date(user.createdAt).toLocaleDateString()}</dd>

        <dt>User ID</dt>
        <dd className="mono">{user.id}</dd>
      </dl>
    </section>
  )
}