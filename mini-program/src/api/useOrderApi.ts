import { http } from 'uview-pro'
import type { MealPeriod } from '@/api/useSystemConfigurationApi'

export type ServerOrderStatus = 'PENDING' | 'PREPARING' | 'READY' | 'COMPLETED' | 'CANCELLED'
export type OrderCancellationSource = 'USER' | 'MERCHANT' | 'SYSTEM'

export interface OrderRecord {
  id: string
  userId: string
  employee: string
  department: string
  date: string
  mealPeriod: MealPeriod
  pickupTime: string
  note: string | null
  cancellationNote: string | null
  cancellationSource: OrderCancellationSource | null
  total: number
  status: ServerOrderStatus
  createdAt: string
  canCancel: boolean
  items: { id: number; productId: number; name: string; price: number; quantity: number }[]
}

interface ApiEnvelope<T> {
  data: T
}

export function useOrderApi() {
  async function listMine() {
    const response = await http.get<ApiEnvelope<OrderRecord[]>>('/api/mini/orders', {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function listWorkbench() {
    const response = await http.get<ApiEnvelope<OrderRecord[]>>('/api/mini/orders/workbench', {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function create(input: {
    clientRequestId: string
    date: string
    mealPeriod: MealPeriod
    pickupTime: string
    note: string
    items: { productId: number; quantity: number }[]
  }) {
    const response = await http.post<ApiEnvelope<OrderRecord>>('/api/mini/orders', input, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function cancel(id: string) {
    const response = await http.put<ApiEnvelope<OrderRecord>>(`/api/mini/orders/${encodeURIComponent(id)}/cancel`, {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function updateStatus(id: string, status: ServerOrderStatus) {
    const response = await http.put<ApiEnvelope<OrderRecord>>(`/api/mini/orders/${encodeURIComponent(id)}/status`, { status }, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  return { listMine, listWorkbench, create, cancel, updateStatus }
}
