import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import CircularProgress from '@mui/material/CircularProgress'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { formatAmount, STATUS_FILTERS } from '../constants.js'
import { SourceChip, StatusChip } from './StatusChip.jsx'

export default function ComplaintList({
  complaints,
  loading,
  statusFilter,
  onStatusFilterChange,
  onSelect,
}) {
  const visible =
    statusFilter === 'ALL'
      ? complaints
      : complaints.filter((complaint) => complaint.status === statusFilter)

  return (
    <Card>
      <CardContent>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          spacing={2}
          sx={{
            mb: 2,
            justifyContent: 'space-between',
            alignItems: { xs: 'stretch', sm: 'center' },
          }}
        >
          <Box>
            <Typography variant="h6">Reklamacje</Typography>
            <Typography variant="body2" color="text.secondary">
              {visible.length} z {complaints.length} zgłoszeń
            </Typography>
          </Box>

          <TextField
            select
            size="small"
            label="Status"
            value={statusFilter}
            onChange={(event) => onStatusFilterChange(event.target.value)}
            sx={{ minWidth: 200 }}
          >
            {STATUS_FILTERS.map((filter) => (
              <MenuItem key={filter.value} value={filter.value}>
                {filter.label}
              </MenuItem>
            ))}
          </TextField>
        </Stack>

        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
            <CircularProgress />
          </Box>
        ) : visible.length === 0 ? (
          <Typography color="text.secondary" sx={{ py: 6, textAlign: 'center' }}>
            Brak reklamacji do wyświetlenia.
          </Typography>
        ) : (
          <TableContainer>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Nr</TableCell>
                  <TableCell>Zamówienie</TableCell>
                  <TableCell align="right">Kwota</TableCell>
                  <TableCell>Data zakupu</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell>Decyzja</TableCell>
                  <TableCell align="right">Akcje</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {visible.map((complaint) => (
                  <TableRow key={complaint.id} hover>
                    <TableCell>{complaint.id}</TableCell>
                    <TableCell>{complaint.orderNumber}</TableCell>
                    <TableCell align="right">{formatAmount(complaint.amount)}</TableCell>
                    <TableCell>{complaint.purchaseDate}</TableCell>
                    <TableCell>
                      <StatusChip status={complaint.status} />
                    </TableCell>
                    <TableCell>
                      <SourceChip source={complaint.decisionSource} />
                    </TableCell>
                    <TableCell align="right">
                      <Button size="small" onClick={() => onSelect(complaint)}>
                        {complaint.status === 'PENDING_MANUAL_REVIEW' ? 'Rozpatrz' : 'Szczegóły'}
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </CardContent>
    </Card>
  )
}
