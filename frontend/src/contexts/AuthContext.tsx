import {
  createContext,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import axios from 'axios'
import {
  AUTH_SESSION_EXPIRED_EVENT,
  AUTH_TOKEN_REFRESHED_EVENT,
  authApi,
  setAccessToken,
} from '../services/api'
import type {
  AuthResponse,
  LoginRequest,
  RegistrationRequest,
  UserResponse,
  UserRole,
} from '../types/auth'

interface AuthContextValue {
  user: UserResponse | null
  token: string | null
  isLoading: boolean
  authError: string | null
  login: (request: LoginRequest) => Promise<UserResponse>
  register: (request: RegistrationRequest) => Promise<UserResponse>
  logout: () => void
  retryAuth: () => void
  hasRole: (role: UserRole) => boolean
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const initialToken = window.sessionStorage.getItem('liftlagbe.token')
  const [user, setUser] = useState<UserResponse | null>(null)
  const [token, setToken] = useState<string | null>(initialToken)
  const [isLoading, setIsLoading] = useState(Boolean(initialToken))
  const [authError, setAuthError] = useState<string | null>(null)
  const [authCheck, setAuthCheck] = useState(0)

  useEffect(() => {
    const onTokenRefreshed = (event: Event) => {
      const refreshedToken = (event as CustomEvent<{ accessToken: string }>).detail.accessToken
      setToken(refreshedToken)
    }
    const onSessionExpired = () => {
      setToken(null)
      setUser(null)
      setIsLoading(false)
      setAuthError(null)
    }
    window.addEventListener(AUTH_TOKEN_REFRESHED_EVENT, onTokenRefreshed)
    window.addEventListener(AUTH_SESSION_EXPIRED_EVENT, onSessionExpired)
    return () => {
      window.removeEventListener(AUTH_TOKEN_REFRESHED_EVENT, onTokenRefreshed)
      window.removeEventListener(AUTH_SESSION_EXPIRED_EVENT, onSessionExpired)
    }
  }, [])

  useEffect(() => {
    if (!token) {
      return
    }
    let active = true
    const isCurrentSession = () =>
      active && window.sessionStorage.getItem('liftlagbe.token') === token
    authApi.get<UserResponse>('/api/auth/me')
      .then((response) => {
        if (isCurrentSession()) {
          setUser(response.data)
          setAuthError(null)
        }
      })
      .catch((caught: unknown) => {
        if (!isCurrentSession()) return
        if (axios.isAxiosError(caught) && (caught.response?.status === 401 || caught.response?.status === 403)) {
          setAccessToken(null)
          window.sessionStorage.removeItem('liftlagbe.refreshToken')
          setToken(null)
          setUser(null)
          setAuthError(null)
          return
        }
        setAuthError('Could not verify your session. Check that the auth service is running, then retry.')
      })
      .finally(() => {
        if (isCurrentSession()) setIsLoading(false)
      })
    return () => {
      active = false
    }
  }, [authCheck, token])

  const login = async (request: LoginRequest): Promise<UserResponse> => {
    const response = await authApi.post<AuthResponse>('/api/auth/login', request)
    if (!response.data.accessToken || !response.data.refreshToken) {
      throw new Error('Login did not return both access and refresh tokens')
    }
    setAccessToken(response.data.accessToken)
    window.sessionStorage.setItem('liftlagbe.refreshToken', response.data.refreshToken)
    setToken(response.data.accessToken)
    setUser(response.data.user)
    setAuthError(null)
    return response.data.user
  }

  const register = async (request: RegistrationRequest): Promise<UserResponse> => {
    const response = await authApi.post<UserResponse>('/api/auth/register', request)
    setUser(response.data)
    setAuthError(null)
    return response.data
  }

  const logout = () => {
    const refreshToken = window.sessionStorage.getItem('liftlagbe.refreshToken')
    setAccessToken(null)
    window.sessionStorage.removeItem('liftlagbe.refreshToken')
    setToken(null)
    setUser(null)
    setIsLoading(false)
    setAuthError(null)
    if (refreshToken) {
      void authApi.post('/api/auth/logout', { refreshToken }).catch(() => {
        console.warn('Server-side refresh-token revocation failed; local session was cleared.')
      })
    }
  }

  const retryAuth = () => {
    setAuthError(null)
    setIsLoading(true)
    setAuthCheck((current) => current + 1)
  }

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      token,
      isLoading,
      authError,
      login,
      register,
      logout,
      retryAuth,
      hasRole: (role: UserRole) => user?.roles.includes(role) ?? false,
    }),
    [user, token, isLoading, authError],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return context
}
