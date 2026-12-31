import { http } from 'uview-pro'

export interface ProductTypeImage {
  name: string
  imageUrl: string | null
  sortOrder: number
}

interface ApiEnvelope<T> {
  data: T
}

export function useProductTypeApi() {
  async function getProductTypes() {
    const response = await http.get<ApiEnvelope<ProductTypeImage[]>>('/api/mini/product-types', {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  return { getProductTypes }
}
