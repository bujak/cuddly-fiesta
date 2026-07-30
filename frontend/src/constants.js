export const STATUS_META = {
  APPROVED: { label: 'Zaakceptowana', color: 'success' },
  REJECTED: { label: 'Odrzucona', color: 'error' },
  PENDING_MANUAL_REVIEW: { label: 'Do weryfikacji', color: 'warning' },
}

export const SOURCE_META = {
  AUTOMATIC_RULES: { label: 'Reguły automatyczne', color: 'default' },
  AI_AGENT: { label: 'Agent AI', color: 'info' },
  HUMAN: { label: 'Pracownik', color: 'secondary' },
}

export const STATUS_FILTERS = [
  { value: 'ALL', label: 'Wszystkie' },
  { value: 'PENDING_MANUAL_REVIEW', label: 'Do weryfikacji' },
  { value: 'APPROVED', label: 'Zaakceptowane' },
  { value: 'REJECTED', label: 'Odrzucone' },
]

const currencyFormat = new Intl.NumberFormat('pl-PL', {
  style: 'currency',
  currency: 'PLN',
})

export const formatAmount = (amount) =>
  typeof amount === 'number' ? currencyFormat.format(amount) : '-'

export const formatDateTime = (isoString) =>
  isoString ? new Date(isoString).toLocaleString('pl-PL') : '-'

export const todayIso = () => new Date().toISOString().slice(0, 10)
