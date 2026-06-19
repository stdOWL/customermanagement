import { useState, type FormEvent } from 'react'
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { useAuth } from '../auth/AuthContext'
import { changePassword } from '../api/auth'
import { errorMessage } from '../api/client'

export function ProfilePage() {
  const { username, role } = useAuth()
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [confirm, setConfirm] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError(null)
    setSuccess(null)
    if (next.length < 8) {
      setError('New password must be at least 8 characters')
      return
    }
    if (next !== confirm) {
      setError('New password and confirmation do not match')
      return
    }
    if (next === current) {
      setError('New password must differ from the current one')
      return
    }
    setBusy(true)
    try {
      await changePassword(current, next)
      setSuccess('Password changed successfully')
      setCurrent('')
      setNext('')
      setConfirm('')
    } catch (err) {
      setError(errorMessage(err, 'Could not change password'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 2 }}>
        Profile
      </Typography>
      <Stack spacing={3} sx={{ maxWidth: 520 }}>
        <Card>
          <CardContent>
            <Typography variant="subtitle2" color="text.secondary">
              Signed in as
            </Typography>
            <Stack direction="row" spacing={1} alignItems="center" sx={{ mt: 1 }}>
              <Typography variant="h6">{username}</Typography>
              {role && <Chip label={role} color="primary" size="small" />}
            </Stack>
          </CardContent>
        </Card>
        <Card>
          <CardContent>
            <Typography variant="h6" sx={{ mb: 2 }}>
              Change password
            </Typography>
            <form onSubmit={handleSubmit}>
              <Stack spacing={2}>
                {error && <Alert severity="error">{error}</Alert>}
                {success && <Alert severity="success">{success}</Alert>}
                <TextField
                  label="Current password"
                  type="password"
                  value={current}
                  onChange={(e) => setCurrent(e.target.value)}
                  required
                  fullWidth
                />
                <TextField
                  label="New password"
                  type="password"
                  value={next}
                  onChange={(e) => setNext(e.target.value)}
                  required
                  fullWidth
                  helperText="At least 8 characters, different from the current one"
                />
                <TextField
                  label="Confirm new password"
                  type="password"
                  value={confirm}
                  onChange={(e) => setConfirm(e.target.value)}
                  required
                  fullWidth
                />
                <Box>
                  <Button type="submit" variant="contained" disabled={busy}>
                    Update password
                  </Button>
                </Box>
              </Stack>
            </form>
          </CardContent>
        </Card>
      </Stack>
    </Box>
  )
}
