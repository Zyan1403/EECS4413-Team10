import { Link } from 'react-router'

/** Shown for any URL that doesn't match a route. */
export default function NotFoundPage() {
  return (
    <section className="placeholder">
      <h1>Page not found</h1>
      <p>
        There's nothing at this address. <Link to="/">Back to the shop floor</Link>
      </p>
    </section>
  )
}
