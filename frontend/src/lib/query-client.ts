import { QueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { AxiosError } from 'axios'

export function createQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        staleTime: 5 * 60 * 1000, // 5 minutes
        gcTime: 10 * 60 * 1000, // 10 minutes
        retry: (failureCount, error) => {
          if (error instanceof AxiosError) {
            const status = error.response?.status
            // Don't retry on 4xx errors
            if (status && status >= 400 && status < 500) return false
          }
          return failureCount < 2
        },
      },
      mutations: {
        onError: (error) => {
          if (error instanceof AxiosError) {
            const status = error.response?.status
            if (status === 400) {
              const data = error.response?.data as { message?: string; detail?: string }
              const msg = data?.message ?? data?.detail ?? 'Invalid request. Please check your input.'
              toast.error(msg)
            }
          }
        },
      },
    },
  })
}
