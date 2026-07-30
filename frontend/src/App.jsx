import { useCallback, useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Container from '@mui/material/Container'
import Snackbar from '@mui/material/Snackbar'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import { fetchComplaints, fetchOrders } from './api/client.js'
import ComplaintDetailsDialog from './components/ComplaintDetailsDialog.jsx'
import ComplaintForm from './components/ComplaintForm.jsx'
import ComplaintList from './components/ComplaintList.jsx'
import { STATUS_META } from './constants.js'

export default function App() {
  const [complaints, setComplaints] = useState([])
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [selected, setSelected] = useState(null)
  const [toast, setToast] = useState(null)

  const showToast = useCallback((message, severity = 'success') => {
    setToast({ message, severity })
  }, [])

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [complaintList, orderList] = await Promise.all([fetchComplaints(), fetchOrders()])
      // Najnowsze zgłoszenia na górze.
      setComplaints([...complaintList].sort((a, b) => b.id - a.id))
      setOrders(orderList)
      setLoadError('')
    } catch (error) {
      setLoadError(error.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleCreated = (complaint) => {
    setComplaints((previous) => [complaint, ...previous])
    const label = STATUS_META[complaint.status]?.label ?? complaint.status
    showToast(
      `Reklamacja #${complaint.id}: ${label}`,
      complaint.status === 'PENDING_MANUAL_REVIEW' ? 'warning' : 'success',
    )
    // Sprawy skierowane do pracownika otwieramy od razu - to sedno demo.
    if (complaint.status === 'PENDING_MANUAL_REVIEW') {
      setSelected(complaint)
    }
  }

  const handleDecided = (updated) => {
    setComplaints((previous) =>
      previous.map((complaint) => (complaint.id === updated.id ? updated : complaint)),
    )
    setSelected(null)
    const label = STATUS_META[updated.status]?.label ?? updated.status
    showToast(
      `Reklamacja #${updated.id}: ${label}`,
      updated.status === 'REJECTED' ? 'info' : 'success',
    )
  }

  return (
    <Box sx={{ minHeight: '100%', bgcolor: 'background.default', pb: 6 }}>
      <AppBar position="static" elevation={0}>
        <Toolbar>
          <Typography variant="h6" component="h1" sx={{ flexGrow: 1 }}>
            Reklamacje produktu
          </Typography>
          <Typography variant="body2" sx={{ opacity: 0.85 }}>
            demo agenta AI
          </Typography>
        </Toolbar>
      </AppBar>

      <Container maxWidth="xl" sx={{ mt: 4 }}>
        {loadError && (
          <Alert severity="error" sx={{ mb: 3 }} onClose={() => setLoadError('')}>
            Nie udało się pobrać danych z backendu: {loadError}. Sprawdź, czy aplikacja Spring Boot
            działa na porcie 8080.
          </Alert>
        )}

        <Box
          sx={{
            display: 'flex',
            flexDirection: { xs: 'column', lg: 'row' },
            gap: 3,
            alignItems: 'flex-start',
          }}
        >
          <Box sx={{ width: { xs: '100%', lg: 400 }, flexShrink: 0 }}>
            <ComplaintForm
              orders={orders}
              onCreated={handleCreated}
              onError={(message) => showToast(message, 'error')}
            />
          </Box>

          <Box sx={{ flexGrow: 1, width: '100%', minWidth: 0 }}>
            <ComplaintList
              complaints={complaints}
              loading={loading}
              statusFilter={statusFilter}
              onStatusFilterChange={setStatusFilter}
              onSelect={setSelected}
            />
          </Box>
        </Box>
      </Container>

      <ComplaintDetailsDialog
        complaint={selected}
        open={Boolean(selected)}
        onClose={() => setSelected(null)}
        onDecided={handleDecided}
        onError={(message) => showToast(message, 'error')}
      />

      <Snackbar
        open={Boolean(toast)}
        autoHideDuration={5000}
        onClose={() => setToast(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      >
        {toast ? (
          <Alert severity={toast.severity} variant="filled" onClose={() => setToast(null)}>
            {toast.message}
          </Alert>
        ) : undefined}
      </Snackbar>
    </Box>
  )
}
