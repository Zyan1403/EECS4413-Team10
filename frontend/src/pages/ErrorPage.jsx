import { Link, useRouteError } from 'react-router'

/** Shown when a page crashes while rendering, instead of a blank screen. */
export default function ErrorPage() {
  const error = useRouteError()
  console.error(error)

  return (
    <main className="site-main">
      <section className="placeholder">
        <h1>Something went wrong</h1>
        <p>
          Try reloading the page, or <Link to="/">go back to the shop floor</Link>.
        </p>
      </section>
    </main>
  )
}
