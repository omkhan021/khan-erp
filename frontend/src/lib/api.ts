import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { toast } from 'sonner'

// Lazy import to avoid circular deps — accessed only at call time
function getAuthStore() {
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  return require('@/stores/auth.store').useAuthStore
}

const api = axios.create({
  baseURL: (process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:8000') + '/api/v1',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
})

// Request interceptor: attach JWT
api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  try {
    const token = getAuthStore().getState().token
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`
    }
  } catch {
    // store not yet initialised during SSR
  }
  return config
})

let isRefreshing = false
let pendingRequests: Array<(token: string) => void> = []

function processQueue(token: string) {
  pendingRequests.forEach((cb) => cb(token))
  pendingRequests = []
}

// Response interceptor: unwrap data, handle errors
api.interceptors.response.use(
  (response) => response.data,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean }

    if (error.response?.status === 401 && !originalRequest._retry) {
      if (isRefreshing) {
        return new Promise((resolve) => {
          pendingRequests.push((token: string) => {
            if (originalRequest.headers) {
              originalRequest.headers.Authorization = `Bearer ${token}`
            }
            resolve(api(originalRequest))
          })
        })
      }

      originalRequest._retry = true
      isRefreshing = true

      try {
        const authStore = getAuthStore()
        await authStore.getState().refreshAuth()
        const newToken = authStore.getState().token
        if (newToken) {
          processQueue(newToken)
          if (originalRequest.headers) {
            originalRequest.headers.Authorization = `Bearer ${newToken}`
          }
          return api(originalRequest)
        }
      } catch {
        pendingRequests = []
        getAuthStore().getState().logout()
        if (typeof window !== 'undefined') {
          window.location.href = '/login'
        }
      } finally {
        isRefreshing = false
      }
    }

    if (error.response?.status === 403) {
      toast.error('Access denied. You do not have permission to perform this action.')
    } else if (error.response?.status === 422) {
      const data = error.response.data as { errors?: Array<{ message: string }> }
      const messages = data?.errors?.map((e) => e.message).join(', ')
      toast.error(`Validation error: ${messages ?? 'Please check your input.'}`)
    } else if (error.response?.status === 500) {
      toast.error('Server error. Please try again later or contact support.')
    } else if (!error.response && error.code === 'ECONNABORTED') {
      toast.error('Request timed out. Please check your connection.')
    }

    return Promise.reject(error)
  }
)

export default api
