import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import CircularProgress from '@mui/material/CircularProgress'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { createComplaint } from '../api/client.js'
import { formatAmount, todayIso } from '../constants.js'

const EMPTY_FORM = {
  orderNumber: '',
  amount: '',
  reason: '',
  purchaseDate: todayIso(),
}

/**
 * Formularz zgłoszenia reklamacji. Walidacja po stronie klienta jest tylko
 * wygodą - backend waliduje niezależnie i zwraca czytelne komunikaty.
 */
export default function ComplaintForm({ orders, onCreated, onError }) {
  const [form, setForm] = useState(EMPTY_FORM)
  const [errors, setErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  const handleChange = (field) => (event) => {
    setForm((previous) => ({ ...previous, [field]: event.target.value }))
    setErrors((previous) => ({ ...previous, [field]: undefined }))
  }

  const handleOrderChange = (event) => {
    const orderNumber = event.target.value
    const order = orders.find((candidate) => candidate.orderNumber === orderNumber)
    setForm((previous) => ({
      ...previous,
      orderNumber,
      // Podpowiadamy kwotę i datę z zamówienia - użytkownik może je nadpisać.
      amount: order ? String(order.amount) : previous.amount,
      purchaseDate: order ? order.purchaseDate : previous.purchaseDate,
    }))
    setErrors((previous) => ({ ...previous, orderNumber: undefined }))
  }

  const validate = () => {
    const found = {}
    if (!form.orderNumber.trim()) found.orderNumber = 'Wybierz numer zamówienia'
    if (!form.amount || Number(form.amount) <= 0) found.amount = 'Podaj kwotę większą od zera'
    if (!form.reason.trim()) found.reason = 'Opisz powód reklamacji'
    if (!form.purchaseDate) found.purchaseDate = 'Podaj datę zakupu'
    else if (form.purchaseDate > todayIso()) found.purchaseDate = 'Data zakupu nie może być z przyszłości'
    setErrors(found)
    return Object.keys(found).length === 0
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    if (!validate()) return

    setSubmitting(true)
    try {
      const created = await createComplaint({
        orderNumber: form.orderNumber.trim(),
        amount: Number(form.amount),
        reason: form.reason.trim(),
        purchaseDate: form.purchaseDate,
      })
      setForm({ ...EMPTY_FORM, purchaseDate: todayIso() })
      onCreated(created)
    } catch (error) {
      onError(error.message)
    } finally {
      setSubmitting(false)
    }
  }

  const selectedOrder = orders.find((order) => order.orderNumber === form.orderNumber)

  return (
    <Card>
      <CardContent>
        <Typography variant="h6" gutterBottom>
          Nowa reklamacja
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          Decyzja zapada od razu: reguły automatyczne, agent AI albo skierowanie do pracownika.
        </Typography>

        <Box component="form" onSubmit={handleSubmit} noValidate>
          <Stack spacing={2}>
            <TextField
              select={orders.length > 0}
              label="Numer zamówienia"
              value={form.orderNumber}
              onChange={orders.length > 0 ? handleOrderChange : handleChange('orderNumber')}
              error={Boolean(errors.orderNumber)}
              helperText={errors.orderNumber}
              fullWidth
            >
              {orders.map((order) => (
                <MenuItem key={order.orderNumber} value={order.orderNumber}>
                  {order.orderNumber} - {order.productName}
                </MenuItem>
              ))}
            </TextField>

            {selectedOrder && (
              <Alert severity="info" variant="outlined">
                {selectedOrder.customerName} - {selectedOrder.productName}, wartość zamówienia{' '}
                {formatAmount(selectedOrder.amount)}
              </Alert>
            )}

            <TextField
              label="Kwota reklamacji (PLN)"
              type="number"
              value={form.amount}
              onChange={handleChange('amount')}
              error={Boolean(errors.amount)}
              helperText={errors.amount ?? 'Do 100 zł i 14 dni od zakupu decyzja jest automatyczna'}
              slotProps={{ htmlInput: { min: 0, step: '0.01' } }}
              fullWidth
            />

            <TextField
              label="Data zakupu"
              type="date"
              value={form.purchaseDate}
              onChange={handleChange('purchaseDate')}
              error={Boolean(errors.purchaseDate)}
              helperText={errors.purchaseDate}
              slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: todayIso() } }}
              fullWidth
            />

            <TextField
              label="Powód reklamacji"
              value={form.reason}
              onChange={handleChange('reason')}
              error={Boolean(errors.reason)}
              helperText={errors.reason ?? 'Im konkretniej, tym łatwiej o decyzję automatyczną'}
              multiline
              minRows={3}
              fullWidth
            />

            <Button
              type="submit"
              variant="contained"
              size="large"
              disabled={submitting}
              startIcon={submitting ? <CircularProgress size={18} color="inherit" /> : null}
            >
              {submitting ? 'Rozpatrywanie...' : 'Zgłoś reklamację'}
            </Button>
          </Stack>
        </Box>
      </CardContent>
    </Card>
  )
}
