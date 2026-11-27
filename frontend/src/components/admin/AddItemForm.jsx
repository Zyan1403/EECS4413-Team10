import { useState } from 'react'
import { addItem } from '../../api/admin.js'
import { fieldErrorsFrom } from '../../formErrors.js'
import Field from '../Field.jsx'

const EMPTY = {
  sku: '',
  name: '',
  description: '',
  categoryId: '',
  brand: '',
  model: '',
  price: '',
  quantity: '0',
  imageUrl: '',
}

/** Up to 8 digits before the point and 2 after, like the items.price column. */
const PRICE = /^\d{1,8}(\.\d{1,2})?$/
const MAX_STARTING_STOCK = 1_000_000

/**
 * Adds a product to the catalog with its starting stock (A12).
 *
 * @param {{ categories: { id: number, name: string, subcategories: object[] }[],
 *           onAdded: (item: object) => void, onCancel: () => void }} props
 *   categories: the sections from /api/categories; a product can go in a section or a subcategory.
 */
export default function AddItemForm({ categories, onAdded, onCancel }) {
  const [values, setValues] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const set = (name) => (event) => setValues({ ...values, [name]: event.target.value })

  function validate() {
    const found = {}
    const required = { sku: 'SKU', name: 'Name', description: 'Description', brand: 'Brand' }
    for (const [key, label] of Object.entries(required)) {
      if (values[key].trim() === '') found[key] = `${label} is required.`
    }
    if (values.categoryId === '') found.categoryId = 'Choose a category.'
    if (!PRICE.test(values.price.trim())) found.price = 'Enter a price such as 249.99 (up to 2 decimals).'
    const quantity = values.quantity.trim()
    if (!/^\d+$/.test(quantity)) found.quantity = 'Enter a whole number of 0 or more.'
    else if (Number(quantity) > MAX_STARTING_STOCK) found.quantity = 'Start with at most 1,000,000 units.'
    return found
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate()
    setErrors(found)
    setFormError(Object.keys(found).length > 0 ? 'Please fix the highlighted fields.' : '')
    if (Object.keys(found).length > 0) return

    setSaving(true)
    try {
      const saved = await addItem({
        sku: values.sku.trim(),
        name: values.name.trim(),
        description: values.description.trim(),
        categoryId: Number(values.categoryId),
        brand: values.brand.trim(),
        model: values.model.trim() || null,
        price: Number(values.price.trim()),
        quantity: Number(values.quantity.trim()),
        imageUrl: values.imageUrl.trim() || null,
      })
      setValues(EMPTY)
      onAdded(saved)
    } catch (error) {
      const fields = error.code === 'SKU_TAKEN' ? { sku: error.message } : fieldErrorsFrom(error)
      setErrors(fields)
      setFormError(Object.keys(fields).length > 0 ? 'Please fix the highlighted fields.' : error.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate aria-labelledby="add-item-title">
      <fieldset className="panel" disabled={saving}>
        <legend id="add-item-title">Add a product</legend>
        {formError && (
          <p className="alert alert--error" role="alert">
            {formError}
          </p>
        )}

        <div className="form-grid">
          <Field
            id="item-sku"
            label="SKU"
            maxLength={20}
            value={values.sku}
            error={errors.sku}
            hint="Unique, e.g. GTR-0099."
            onChange={set('sku')}
          />
          <Field id="item-name" label="Name" maxLength={120} value={values.name} error={errors.name} onChange={set('name')} />
          <div className="field">
            <label htmlFor="item-category">Category</label>
            <select
              id="item-category"
              value={values.categoryId}
              aria-invalid={errors.categoryId ? 'true' : undefined}
              aria-describedby={errors.categoryId ? 'item-category-error' : undefined}
              onChange={set('categoryId')}
            >
              <option value="">Choose…</option>
              {categories.map((section) => [
                <option key={section.id} value={section.id}>
                  {section.name}
                </option>,
                ...section.subcategories.map((sub) => (
                  <option key={sub.id} value={sub.id}>
                    {section.name} › {sub.name}
                  </option>
                )),
              ])}
            </select>
            {errors.categoryId && (
              <p id="item-category-error" className="field__error">
                {errors.categoryId}
              </p>
            )}
          </div>
          <Field id="item-brand" label="Brand" maxLength={60} value={values.brand} error={errors.brand} onChange={set('brand')} />
          <Field
            id="item-model"
            label="Model (optional)"
            maxLength={60}
            value={values.model}
            error={errors.model}
            onChange={set('model')}
          />
          <Field
            id="item-price"
            label="Price (CAD)"
            inputMode="decimal"
            placeholder="0.00"
            value={values.price}
            error={errors.price}
            onChange={set('price')}
          />
          <Field
            id="item-quantity"
            label="Starting stock"
            inputMode="numeric"
            value={values.quantity}
            error={errors.quantity}
            onChange={set('quantity')}
          />
          <Field
            id="item-image"
            label="Image URL (optional)"
            maxLength={255}
            value={values.imageUrl}
            error={errors.imageUrl}
            hint="Leave blank to use /images/<SKU>.jpg."
            onChange={set('imageUrl')}
          />
          <div className="field form-grid__wide">
            <label htmlFor="item-description">Description</label>
            <textarea
              id="item-description"
              rows={4}
              maxLength={5000}
              value={values.description}
              aria-invalid={errors.description ? 'true' : undefined}
              aria-describedby={errors.description ? 'item-description-error' : undefined}
              onChange={set('description')}
            />
            {errors.description && (
              <p id="item-description-error" className="field__error">
                {errors.description}
              </p>
            )}
          </div>
        </div>

        <div className="admin-filters__actions">
          <button type="submit" className="button button--primary">
            {saving ? 'Adding…' : 'Add product'}
          </button>
          <button type="button" className="button" onClick={onCancel}>
            Cancel
          </button>
        </div>
      </fieldset>
    </form>
  )
}
