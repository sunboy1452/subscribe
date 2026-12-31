import { http } from 'uview-pro'
import type { MealPeriod } from '@/api/useSystemConfigurationApi'

export type MenuSaleMode = 'WEEKLY' | 'MONTHLY_DATE'

export interface PublishedMenuProduct {
  id: number
  name: string
  category: string
  description: string | null
  tag: string | null
  price: number
  stock: number
  sold: number
  active: boolean
  imageUrl: string | null
  updatedAt: string
}

export interface PublishedMenu {
  mode: MenuSaleMode
  date: string
  saleDayKey: string
  mealPeriod: MealPeriod
  published: boolean
  items: PublishedMenuProduct[]
}

interface ApiEnvelope<T> {
  data: T
}

export function useMenuApi() {
  async function getPublishedMenu(date: string, mealPeriod: MealPeriod) {
    const response = await http.get<ApiEnvelope<PublishedMenu>>(`/api/menus/public?date=${encodeURIComponent(date)}&mealPeriod=${encodeURIComponent(mealPeriod)}`, {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  return { getPublishedMenu }
}
