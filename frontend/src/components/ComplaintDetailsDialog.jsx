import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Divider from '@mui/material/Divider'
import FormControlLabel from '@mui/material/FormControlLabel'
import FormLabel from '@mui/material/FormLabel'
import Paper from '@mui/material/Paper'
import Radio from '@mui/material/Radio'
import RadioGroup from '@mui/material/RadioGroup'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { decideComplaint } from '../api/client.js'
import { formatAmount, formatDateTime } from '../constants.js'
import { SourceChip, StatusChip } from './StatusChip.jsx'

function Field({ label, children }) {
  return (
    <Box sx={{ minWidth: 160 }}>
      <Typography variant="caption" color="text.secondary" display="block">
        {label}
      </Typography>
      <Typography variant="body2" component="div">
        {children ?? '-'}
      </Typography>
    </Box>
  )
}

/**
 * Szczegóły reklamacji wraz ze śladem decyzyjnym agenta.
 * Dla zgłoszeń oczekujących pokazuje formularz decyzji pracownika.
 */
export default function ComplaintDetailsDialog({ complaint, open, onClose, onDecided, onError }) {
  const [decision, setDecision] = useState('APPROVED')
  const [justification, setJustification] = useState('')
  const [justificationError, setJustificationError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // Reset formularza przy każdym otwarciu innej reklamacji.
  useEffect(() => {
    if (open) {
      setDecision('APPROVED')
      setJustification('')
      setJustificationError('')
    }
  }, [open, complaint?.id])

  if (!complaint) return null

  const awaitingReview = complaint.status === 'PENDING_MANUAL_REVIEW'

  const handleSubmit = async (event) => {
    event.preventDefault()
    if (!justification.trim()) {
      setJustificationError('Uzasadnienie jest wymagane')
      return
    }

    setSubmitting(true)
    try {
      const updated = await decideComplaint(complaint.id, {
        decision,
        justification: justification.trim(),
      })
      onDecided(updated)
    } catch (error) {
      onError(error.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Dialog open={open} onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>
        <Stack
          direction="row"
          spacing={1.5}
          useFlexGap
          sx={{ alignItems: 'center', flexWrap: 'wrap' }}
        >
          <span>Reklamacja #{complaint.id}</span>
          <StatusChip status={complaint.status} />
          <SourceChip source={complaint.decisionSource} />
        </Stack>
      </DialogTitle>

      <DialogContent dividers>
        <Stack spacing={2.5}>
          <Stack direction="row" spacing={3} useFlexGap sx={{ flexWrap: 'wrap' }}>
            <Field label="Numer zamówienia">{complaint.orderNumber}</Field>
            <Field label="Kwota">{formatAmount(complaint.amount)}</Field>
            <Field label="Data zakupu">{complaint.purchaseDate}</Field>
            <Field label="Kategoria">{complaint.category}</Field>
            <Field label="Pewność">
              {typeof complaint.confidence === 'number'
                ? `${Math.round(complaint.confidence * 100)}%`
                : '-'}
            </Field>
            <Field label="Zgłoszono">{formatDateTime(complaint.createdAt)}</Field>
            {/* Agent zapisuje decyzję także przy eskalacji, stąd neutralna etykieta. */}
            <Field label="Ostatnia decyzja">{formatDateTime(complaint.decidedAt)}</Field>
            {complaint.evaluatedBy && <Field label="Oceniający">{complaint.evaluatedBy}</Field>}
          </Stack>

          <Box>
            <Typography variant="caption" color="text.secondary" display="block">
              Powód podany przez klienta
            </Typography>
            <Typography variant="body2">{complaint.reason}</Typography>
          </Box>

          {complaint.justification && (
            <Alert severity={complaint.status === 'REJECTED' ? 'error' : 'info'} variant="outlined">
              {complaint.justification}
            </Alert>
          )}

          {complaint.agentTrace?.length > 0 && (
            <Box>
              <Typography variant="subtitle2" gutterBottom>
                Ślad decyzyjny
              </Typography>
              <Paper variant="outlined" sx={{ p: 1.5, bgcolor: 'grey.50' }}>
                <Stack spacing={0.75}>
                  {complaint.agentTrace.map((step, index) => (
                    <Typography
                      key={index}
                      variant="caption"
                      component="div"
                      sx={{ fontFamily: 'monospace', wordBreak: 'break-word' }}
                    >
                      {step}
                    </Typography>
                  ))}
                </Stack>
              </Paper>
            </Box>
          )}

          {awaitingReview && (
            <>
              <Divider />
              <Box component="form" onSubmit={handleSubmit} noValidate>
                <Typography variant="subtitle1" gutterBottom>
                  Panel pracownika
                </Typography>
                <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
                  Agent nie odrzuca reklamacji samodzielnie - ostateczną decyzję podejmuje pracownik.
                </Typography>

                <Stack spacing={2}>
                  <Box>
                    <FormLabel>Decyzja</FormLabel>
                    <RadioGroup
                      row
                      value={decision}
                      onChange={(event) => setDecision(event.target.value)}
                    >
                      <FormControlLabel
                        value="APPROVED"
                        control={<Radio color="success" />}
                        label="Akceptuj"
                      />
                      <FormControlLabel
                        value="REJECTED"
                        control={<Radio color="error" />}
                        label="Odrzuć"
                      />
                    </RadioGroup>
                  </Box>

                  <TextField
                    label="Uzasadnienie decyzji"
                    value={justification}
                    onChange={(event) => {
                      setJustification(event.target.value)
                      setJustificationError('')
                    }}
                    error={Boolean(justificationError)}
                    helperText={justificationError}
                    multiline
                    minRows={2}
                    fullWidth
                  />

                  <Button
                    type="submit"
                    variant="contained"
                    color={decision === 'APPROVED' ? 'success' : 'error'}
                    disabled={submitting}
                    startIcon={submitting ? <CircularProgress size={18} color="inherit" /> : null}
                    sx={{ alignSelf: 'flex-start' }}
                  >
                    {decision === 'APPROVED' ? 'Zaakceptuj reklamację' : 'Odrzuć reklamację'}
                  </Button>
                </Stack>
              </Box>
            </>
          )}
        </Stack>
      </DialogContent>

      <DialogActions>
        <Button onClick={onClose}>Zamknij</Button>
      </DialogActions>
    </Dialog>
  )
}
