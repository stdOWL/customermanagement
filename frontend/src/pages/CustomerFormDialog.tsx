import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react'
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
} from '@mui/material'
import type { Customer, CustomerRequest } from '../types'
import { createCustomer, updateCustomer } from '../api/customers'
import { errorMessage } from '../api/client'

interface Props {
  open: boolean
  /** The customer to edit, or `null` to create a new one. */
  customer: Customer | null
  onClose: () => void
  onSaved: () => void
}

const EMPTY: CustomerRequest = { firstName: '', lastName: '', email: '', phone: '' }

// Mirrors the backend @Email(regexp=...) so both sides agree on what "valid" means.
const EMAIL_RE = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/

export function CustomerFormDialog({ open, customer, onClose, onSaved }: Props) {
  const [form, setForm] = useState<CustomerRequest>(EMPTY)
  const [error, setError] = useState<string | null>(null)
  const [emailError, setEmailError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (open) {
      setError(null)
      setEmailError(null)
      setForm(
        customer
          ? {
              firstName: customer.firstName,
              lastName: customer.lastName,
              email: customer.email,
              phone: customer.phone ?? '',
            }
          : EMPTY,
      )
    }
  }, [open, customer])

  const update = (field: keyof CustomerRequest) => (e: ChangeEvent<HTMLInputElement>) => {
    if (field === 'email') setEmailError(null)
    setForm((f) => ({ ...f, [field]: e.target.value }))
  }

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError(null)
    const email = form.email.trim()
    if (!EMAIL_RE.test(email)) {
      setEmailError('Enter a valid email address, e.g. name@example.com')
      return
    }
    setBusy(true)
    try {
      const payload: CustomerRequest = {
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email,
        phone: form.phone?.trim() ? form.phone.trim() : null,
      }
      if (customer) {
        await updateCustomer(customer.id, payload)
      } else {
        await createCustomer(payload)
      }
      onSaved()
    } catch (err) {
      setError(errorMessage(err, 'Could not save customer'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <form onSubmit={handleSubmit}>
        <DialogTitle>{customer ? 'Edit customer' : 'New customer'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField label="First name" value={form.firstName} onChange={update('firstName')} required autoFocus fullWidth />
            <TextField label="Last name" value={form.lastName} onChange={update('lastName')} required fullWidth />
            <TextField
              label="Email"
              type="email"
              value={form.email}
              onChange={update('email')}
              required
              fullWidth
              error={Boolean(emailError)}
              helperText={emailError}
            />
            <TextField label="Phone" value={form.phone ?? ''} onChange={update('phone')} fullWidth />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose} disabled={busy}>
            Cancel
          </Button>
          <Button type="submit" variant="contained" disabled={busy}>
            {customer ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
