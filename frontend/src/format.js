const money = new Intl.NumberFormat('en-CA', { style: 'currency', currency: 'CAD' })

/** 59.9 -> "$59.90". Prices come from the backend as plain numbers. */
export function formatMoney(amount) {
  return money.format(amount)
}

const dateTime = new Intl.DateTimeFormat('en-CA', { dateStyle: 'long', timeStyle: 'short' })

/** "2026-11-27T15:04:05Z" -> "November 27, 2026 at 10:04 a.m." in the browser's time zone. */
export function formatDateTime(isoString) {
  return dateTime.format(new Date(isoString))
}
