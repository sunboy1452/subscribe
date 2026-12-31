import { http } from 'uview-pro'

export type ReservationStatus = 'PENDING' | 'COMPLETED' | 'CANCELLED'

export interface ReservationRecord {
  id: string
  userId: string
  employee: string
  department: string
  service: string
  date: string
  time: string
  status: ReservationStatus
  createdAt: string
}

export interface ReservationServiceOption {
  id: string
  name: string
  description: string
}

export interface ReservationSlotOption {
  time: string
  capacity: number
  remaining: number
  available: boolean
}

export interface ReservationOptions {
  services: ReservationServiceOption[]
  slots: ReservationSlotOption[]
  reservationOpen: boolean
  reservationDayCount: number
  reservationDateMode: 'SINGLE_DATE' | 'MULTIPLE_DATES'
}

interface ApiEnvelope<T> {
  data: T
}

interface ReservationPage {
  data: ReservationRecord[]
  meta: { page: number; pageSize: number; total: number; totalPages: number }
}

export function useReservationApi() {
  async function options(service: string, dates: string[]) {
    const query = [`service=${encodeURIComponent(service)}`, ...dates.map(date => `dates=${encodeURIComponent(date)}`)].join('&')
    const response = await http.get<ApiEnvelope<ReservationOptions>>(`/api/mini/reservations/options?${query}`, {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function listMine() {
    const response = await http.get<ApiEnvelope<ReservationPage>>('/api/mini/reservations', {}, {
      meta: { loading: false, toast: false },
    })
    return response.data.data
  }

  async function create(service: string, dates: string[], time: string, clientRequestId: string) {
    const response = await http.post<ApiEnvelope<ReservationRecord[]>>('/api/mini/reservations', { service, dates, time, clientRequestId }, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  return { options, listMine, create }
}
