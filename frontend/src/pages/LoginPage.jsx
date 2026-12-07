import { useRef, useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth.js'
import { EMAIL_PATTERN } from '../components/accountHelpers.js'
import Field from '../components/Field.jsx'
import FormSummary from '../components/FormSummary.jsx'
import { MAX } from '../forms/rules.js'
import { useFormValidation } from '../forms/useFormValidation.js'

/**
 * Sign in (spec "J. Registration View", log in; C04). Afterwards goes back to the page that sent
 * the visitor here (RequireAuth and the checkout page pass it as location.state.from), or home.
 */
export default function LoginPage() {
  const { user, loading, signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const redirectTo = location.state?.from ?? '/'
  const formRef = useRef(null)

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const form = useFormValidation(() => {
    const found = {}
    if (email.trim() === '') found.email = 'Enter your email address.'
    else if (!EMAIL_PATTERN.test(email.trim())) found.email = 'Enter a valid email address, like name@example.com.'
    if (password === '') found.password = 'Enter your password.'
    return found
  })

  if (!loading && user) return <Navigate to={redirectTo} replace />

  async function handleSubmit(event) {
    event.preventDefault()
    if (!form.check(event.currentTarget)) return

    setSubmitting(true)
    try {
      await signIn(email.trim(), password)
      navigate(redirectTo, { replace: true })
    } catch (error) {
      setPassword('')
      setSubmitting(false)
      // A wrong password and an unknown email get the same message on purpose.
      form.fail(error, formRef.current, { INVALID_CREDENTIALS: 'Incorrect email or password.' })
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

      <form ref={formRef} onSubmit={handleSubmit} noValidate>
        <FormSummary {...form.summaryProps} />
        <Field
          id="login-email"
          label="Email"
          type="email"
          autoComplete="email"
          maxLength={MAX.email}
          value={email}
          error={form.errors.email}
          disabled={submitting}
          onChange={(event) => form.track('email', setEmail)(event.target.value)}
        />
        <Field
          id="login-password"
          label="Password"
          type="password"
          autoComplete="current-password"
          value={password}
          error={form.errors.password}
          disabled={submitting}
          onChange={(event) => form.track('password', setPassword)(event.target.value)}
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
