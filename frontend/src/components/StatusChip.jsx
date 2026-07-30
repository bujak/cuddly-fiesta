import Chip from '@mui/material/Chip'
import { SOURCE_META, STATUS_META } from '../constants.js'

export function StatusChip({ status, size = 'small' }) {
  const meta = STATUS_META[status] ?? { label: status ?? '-', color: 'default' }
  return <Chip label={meta.label} color={meta.color} size={size} />
}

export function SourceChip({ source, size = 'small' }) {
  if (!source) return null
  const meta = SOURCE_META[source] ?? { label: source, color: 'default' }
  return <Chip label={meta.label} color={meta.color} size={size} variant="outlined" />
}
