import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import api from '../lib/api'

const AuthContext = createContext(null)
const TOKEN_KEY = 'localboost_token'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const token = localStorage.getItem(TOKEN_KEY)
    if (!token) {
      setLoading(false)
      return
    }
    api.get('/auth/me')
      .then(({ data }) => setUser(data))
      .catch(() => localStorage.removeItem(TOKEN_KEY))
      .finally(() => setLoading(false))
  }, [])

  const value = useMemo(() => ({
    user,
    loading,
    async signIn(credentials) {
      const { data } = await api.post('/auth/login', credentials)
      localStorage.setItem(TOKEN_KEY, data.token)
      setUser(data.user)
      return data.user
    },
    async signUp(details) {
      const { data } = await api.post('/auth/register', details)
      localStorage.setItem(TOKEN_KEY, data.token)
      setUser(data.user)
      return data.user
    },
    signOut() {
      localStorage.removeItem(TOKEN_KEY)
      setUser(null)
    },
  }), [user, loading])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider')
  return context
}
