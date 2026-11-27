import { useAuth } from '../auth/useAuth.js'
import ProfileForm from '../components/account/ProfileForm.jsx'
import PurchaseHistory from '../components/account/PurchaseHistory.jsx'
import './AccountPage.css'

/**
 * The account page (spec "Profile/account page"; C06-C08): the customer's details, which they can
 * update, and their purchase history. Signed-in only (the route is wrapped in RequireAuth).
 */
export default function AccountPage() {
  const { user } = useAuth()

  return (
    <section className="account">
      <h1>My account</h1>
      <p className="muted">Signed in as {user.email}.</p>

      <div className="account__layout">
        <ProfileForm />
        <PurchaseHistory />
      </div>
    </section>
  )
}
