import { createTheme } from '@mui/material/styles'

const theme = createTheme({
  palette: {
    background: { default: '#f4f6f8' },
    primary: { main: '#1f4d7a' },
  },
  shape: { borderRadius: 10 },
  typography: {
    h5: { fontWeight: 600 },
    h6: { fontWeight: 600 },
  },
  components: {
    MuiCard: {
      defaultProps: { variant: 'outlined' },
    },
  },
})

export default theme
