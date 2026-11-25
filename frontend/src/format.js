const money = new Intl.NumberFormat('en-CA', { style: 'currency', currency: 'CAD' })

/** 59.9 -> "$59.90". Prices come from the backend as plain numbers. */
export function formatMoney(amount) {
  return money.format(amount)
}
