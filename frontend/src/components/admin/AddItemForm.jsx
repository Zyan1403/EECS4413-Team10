import { useRef, useState } from 'react'
import { addItem } from '../../api/admin.js'
import { useFormValidation } from '../../forms/useFormValidation.js'
import Field from '../Field.jsx'
import FormSummary from '../FormSummary.jsx'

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

/** Longest value the backend accepts for each text field (NewItemRequest). */
const MAX = { sku: 20, name: 120, description: 5000, brand: 60, model: 60, imageUrl: 255 }
/** Up to 8 digits before the point and 2 after, like the items.price column. */
const PRICE = /^\d{1,8}(\.\d{1,2})?$/
const MAX_STARTING_STOCK = 1_000_000

/** Returns { field: message } for every problem with a new product, {} when it can be sent. */
function validateItem(values) {
  const found = {}
  const required = { sku: 'SKU', name: 'Name', description: 'Description', brand: 'Brand' }
  for (const [key, label] of Object.entries(required)) {
    if (values[key].trim() === '') found[key] = `${label} is required.`
  }
  for (const [key, max] of Object.entries(MAX)) {
    if (!found[key] && values[key].trim().length > max) found[key] = `Use at most ${max} characters.`
  }
  if (!found.sku && /\s/.test(values.sku.trim())) found.sku = 'A SKU can’t contain spaces.'
  if (values.categoryId === '') found.categoryId = 'Choose a category.'

  const price = values.price.trim()
  if (price === '') found.price = 'Price is required.'
  else if (!PRICE.test(price)) found.price = 'Enter a price such as 249.99 (up to 2 decimals).'

  const quantity = values.quantity.trim()
  if (!/^\d+$/.test(quantity)) found.quantity = 'Enter a whole number of 0 or more.'
  else if (Number(quantity) > MAX_STARTING_STOCK) found.quantity = 'Start with at most 1,000,000 units.'

  const imageUrl = values.imageUrl.trim()
  if (!found.imageUrl && imageUrl && !/^(https?:\/\/|\/)\S+$/.test(imageUrl)) {
    found.imageUrl = 'Use a web address (https://…) or a path starting with /.'
  }
  return found
}

/**
 * Adds a product to the catalog with its starting stock (A12).
 *
 * @param {{ categories: { id: number, name: string, subcategories: object[] }[],
 *           onAdded: (item: object) => void, onCancel: () => void }} props
 *   categories: the sections from /api/categories; a product can go in a section or a subcategory.
 */
export default function AddItemForm({ categories, onAdded, onCancel }) {
  const [values, setValues] = useState(EMPTY)
  const [saving, setSaving] = useState(false)
  const formRef = useRef(null)

  const form = useFormValidation(() => validateItem(values))
  const { errors } = form
  const set = (name) => (event) => form.track('', setValues, values)({ ...values, [name]: event.target.value })

  async function handleSubmit(event) {
    event.preventDefault()
    if (!form.check(event.currentTarget)) return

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
      form.reset()
      onAdded(saved)
    } catch (error) {
      setSaving(false)
      form.fail(error, formRef.current, {
        SKU_TAKEN: { sku: 'Another product already uses this SKU.' },
      })
    }
  }

  return (
    <form ref={formRef} onSubmit={handleSubmit} noValidate aria-labelledby="add-item-title">
      <fieldset className="panel" disabled={saving}>
        <legend id="add-item-title">Add a product</legend>
        <FormSummary {...form.summaryProps} />

        <div className="form-grid">
          <Field
            id="item-sku"
            label="SKU"
            maxLength={MAX.sku}
            value={values.sku}
            error={errors.sku}
            hint="Unique, e.g. GTR-0099."
            onChange={set('sku')}
          />
          <Field id="item-name" label="Name" maxLength={MAX.name} value={values.name} error={errors.name} onChange={set('name')} />
          <Field
            as="select"
            id="item-category"
            label="Category"
            value={values.categoryId}
            error={errors.categoryId}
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
          </Field>
          <Field id="item-brand" label="Brand" maxLength={MAX.brand} value={values.brand} error={errors.brand} onChange={set('brand')} />
          <Field
            id="item-model"
            label="Model (optional)"
            maxLength={MAX.model}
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
            maxLength={MAX.imageUrl}
            value={values.imageUrl}
            error={errors.imageUrl}
            hint="Leave blank to use /images/<SKU>.jpg."
            onChange={set('imageUrl')}
          />
          <div className="form-grid__wide">
            <Field
              as="textarea"
              id="item-description"
              label="Description"
              rows={4}
              maxLength={MAX.description}
              value={values.description}
              error={errors.description}
              onChange={set('description')}
            />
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
