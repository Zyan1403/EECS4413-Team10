/**
 * Temporary body for pages that haven't been built yet. Delete it from a page once
 * that page has real content.
 *
 * @param {{ title: string, spec?: string, children?: React.ReactNode }} props
 *   spec: which view in the project spec this page covers, e.g. "G. Catalog View"
 */
export default function PagePlaceholder({ title, spec, children }) {
  return (
    <section className="placeholder">
      <h1>{title}</h1>
      {spec && <p className="placeholder__spec">Spec: {spec}</p>}
      {children}
      <p className="placeholder__note">This page is a placeholder.</p>
    </section>
  )
}
