export interface ApiResponse<T> {
  data: T
  message: string
  success: boolean
}

export interface PageResponse<T> {
  data: T[]
  total: number
  page: number
  pageSize: number
  totalPages: number
}

export interface ErrorDetail {
  field?: string
  message: string
  code?: string
}

export interface ApiError {
  message: string
  errors?: ErrorDetail[]
  statusCode: number
}

export interface PaginationParams {
  page?: number
  pageSize?: number
  sortBy?: string
  sortOrder?: 'asc' | 'desc'
  search?: string
}
