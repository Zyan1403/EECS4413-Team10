import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import Field from '../components/Field.jsx'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/**
 * Sign in (spec "J. Registration View", log in; C04). Afterwards goes back to the page that sent
 * the visitor here (RequireAuth and the checkout page pass it as location.state.from), or home.
 */
export default function LoginPage() {
  const { user, loading, signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const redirectTo = location.state?.from ?? '/'

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (!loading && user) return <Navigate to={redirectTo} replace />

  function validate() {
    const found = {}
    if (!EMAIL_PATTERN.test(email.trim())) found.email = 'Enter a valid email address.'
    if (password === '') found.password = 'Enter your password.'
    return found
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      await signIn(email.trim(), password)
      navigate(redirectTo, { replace: true })
    } catch (error) {
      // A wrong password and an unknown email get the same message on purpose.
      setFormError(error.status === 401 ? 'Incorrect email or password.' : error.message)
      setPassword('')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-card">
      <h1>Sign in</h1>
      {location.state?.registered ? (
        <p role="status">Your account was created. Please sign in.</p>
      ) : (
        location.state?.from && <p className="muted">Please sign in to continue.</p>
      )}

      <form onSubmit={handleSubmit} noValidate>
        {formError && (
          <p className="alert alert--error" role="alert">
            {formError}
          </p>
        )}
        <Field
          id="login-email"
          label="Email"
          type="email"
          autoComplete="email"
          value={email}
          error={errors.email}
          disabled={submitting}
          onChange={(event) => setEmail(event.target.value)}
        />
        <Field
          id="login-password"
          label="Password"
          type="password"
          autoComplete="current-password"
          value={password}
          error={errors.password}
          disabled={submitting}
          onChange={(event) => setPassword(event.target.value)}
        />
        <button type="submit" className="button button--primary" disabled={submitting}>
          {submitting ? 'Signing in…' : 'Sign in'}
        </button>
      </form>

      <p className="muted">
        New here?{' '}
        <Link to="/register" state={location.state}>
          Create an account
        </Link>
      </p>
    </section>
  )
}
