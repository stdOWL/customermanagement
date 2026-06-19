import { AppBar, Box, Button, Chip, Container, Stack, Toolbar, Typography } from '@mui/material'
import { Link as RouterLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

/** Application chrome: top navigation bar, the signed-in user chip, logout, and page outlet. */
export function Layout() {
  const { username, role, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  const navButton = (to: string, label: string) => (
    <Button
      color="inherit"
      component={RouterLink}
      to={to}
      sx={{ fontWeight: location.pathname === to ? 700 : 400 }}
    >
      {label}
    </Button>
  )

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'grey.100' }}>
      <AppBar position="static">
        <Toolbar>
          <Typography variant="h6" sx={{ mr: 4 }}>
            Customer Management
          </Typography>
          <Stack direction="row" spacing={1} sx={{ flexGrow: 1 }}>
            {navButton('/customers', 'Customers')}
            {navButton('/profile', 'Profile')}
          </Stack>
          {username && (
            <Chip
              label={`${username} · ${role}`}
              size="small"
              sx={{ mr: 2, color: 'white', bgcolor: 'rgba(255,255,255,0.2)' }}
            />
          )}
          <Button color="inherit" onClick={handleLogout}>
            Logout
          </Button>
        </Toolbar>
      </AppBar>
      <Container maxWidth="lg" sx={{ py: 4 }}>
        <Outlet />
      </Container>
    </Box>
  )
}
