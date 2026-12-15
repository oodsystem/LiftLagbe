import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios'

const ACCESS_TOKEN_KEY = 'liftlagbe.token'
const REFRESH_TOKEN_KEY = 'liftlagbe.refreshToken'
export const AUTH_TOKEN_REFRESHED_EVENT = 'liftlagbe:token-refreshed'
export const AUTH_SESSION_EXPIRED_EVENT = 'liftlagbe:session-expired'
const authBaseUrl = import.meta.env.VITE_AUTH_API_URL ?? 'http://localhost:8081'

interface TokenResponse {
  accessToken: string | null
  refreshToken: string | null
}

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

let refreshRequest: Promise<string | null> | null = null
let currentAccessToken = window.sessionStorage.getItem(ACCESS_TOKEN_KEY)

export function setAccessToken(token: string | null): void {
  currentAccessToken = token
  if (token) {
    window.sessionStorage.setItem(ACCESS_TOKEN_KEY, token)
  } else {
    window.sessionStorage.removeItem(ACCESS_TOKEN_KEY)
  }
}

function expireSession(): void {
  setAccessToken(null)
  window.sessionStorage.removeItem(REFRESH_TOKEN_KEY)
  window.dispatchEvent(new Event(AUTH_SESSION_EXPIRED_EVENT))
}

function refreshAccessToken(): Promise<string | null> {
  if (refreshRequest) {
    return refreshRequest
  }

  const refreshToken = window.sessionStorage.getItem(REFRESH_TOKEN_KEY)
  if (!refreshToken) {
    expireSession()
    return Promise.resolve(null)
  }

  refreshRequest = axios.post<TokenResponse>(`${authBaseUrl}/api/auth/refresh`, { refreshToken })
    .then(({ data }) => {
      if (!data.accessToken || !data.refreshToken) {
        throw new Error('Refresh response did not contain both tokens')
      }
      setAccessToken(data.accessToken)
      window.sessionStorage.setItem(REFRESH_TOKEN_KEY, data.refreshToken)
      window.dispatchEvent(new CustomEvent(AUTH_TOKEN_REFRESHED_EVENT, {
        detail: { accessToken: data.accessToken },
      }))
      return data.accessToken
    })
    .catch((error: unknown) => {
      if (axios.isAxiosError(error) && [401, 403].includes(error.response?.status ?? 0)) {
        expireSession()
        return null
      }
      throw error
    })
    .finally(() => {
      refreshRequest = null
    })

  return refreshRequest
}

export function createApiClient(baseUrl: string): AxiosInstance {
  const client = axios.create({
    baseURL: baseUrl,
    headers: {
      'Content-Type': 'application/json',
    },
  })

  client.interceptors.request.use((config) => {
    const token = currentAccessToken ?? window.sessionStorage.getItem(ACCESS_TOKEN_KEY)
    if (token && !config.headers.has('Authorization')) {
      config.headers.set('Authorization', `Bearer ${token}`)
    }
    return config
  })

  client.interceptors.response.use(
    (response) => response,
    async (error: unknown) => {
      if (!axios.isAxiosError(error) || error.response?.status !== 401 || !error.config) {
        return Promise.reject(error)
      }
      const config = error.config as RetryableRequestConfig
      const authEndpoint = /\/api\/auth\/(login|register|refresh|logout)(?:$|\?)/.test(config.url ?? '')
      if (authEndpoint) {
        return Promise.reject(error)
      }
      if (config._retry) {
        return Promise.reject(error)
      }

      config._retry = true
      const accessToken = await refreshAccessToken()
      if (!accessToken) {
        return Promise.reject(error)
      }
      config.headers.set('Authorization', `Bearer ${accessToken}`)
      return client.request(config)
    },
  )

  return client
}

export const authApi = createApiClient(authBaseUrl)
export const rideApi = createApiClient(
  import.meta.env.VITE_RIDE_API_URL ?? 'http://localhost:8082',
)
export const sharingApi = createApiClient(
  import.meta.env.VITE_SHARING_API_URL ?? 'http://localhost:8083',
)
export const paymentApi = createApiClient(
  import.meta.env.VITE_PAYMENT_API_URL ?? 'http://localhost:8084',
)
export const notificationApi = createApiClient(
  import.meta.env.VITE_NOTIFICATION_API_URL ?? 'http://localhost:8085',
)
