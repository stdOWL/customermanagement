import { createContext, useContext, useMemo, useState, type ReactNode } from 'react'
import { clearAuth, loadAuth, saveAuth } from '../api/client'
import { login as loginApi } from '../api/auth'
import type { Role } from '../types'

interface AuthState {
  username: string | null
  role: Role | null
  isAuthenticated: boolean
  isAdmin: boolean
  login: (username: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthState | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [auth, setAuth] = useState(() => loadAuth())

  const value = useMemo<AuthState>(
    () => ({
      username: auth?.username ?? null,
      role: auth?.role ?? null,
      isAuthenticated: auth !== null,
      isAdmin: auth?.role === 'ADMIN',
      login: async (username, password) => {
        const res = await loginApi(username, password)
        const stored = { token: res.accessToken, username: res.username, role: res.role }
        saveAuth(stored)
        setAuth(stored)
      },
      logout: () => {
        clearAuth()
        setAuth(null)
      },
    }),
    [auth],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider')
  return ctx
}
