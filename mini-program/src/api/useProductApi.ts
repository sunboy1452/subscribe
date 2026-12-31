import { http } from 'uview-pro'

export interface AllDishProduct {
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
  likeCount: number
  likedByCurrentUser: boolean
}

export interface ProductLikeState {
  productId: number
  likeCount: number
  liked: boolean
}

interface ApiEnvelope<T> {
  data: T
}

export function useProductApi() {
  async function getAllDishes() {
    const response = await http.get<ApiEnvelope<AllDishProduct[]>>('/api/mini/products', {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function likeDish(productId: number) {
    const response = await http.put<ApiEnvelope<ProductLikeState>>(`/api/mini/products/${productId}/like`, {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  async function unlikeDish(productId: number) {
    const response = await http.delete<ApiEnvelope<ProductLikeState>>(`/api/mini/products/${productId}/like`, {}, {
      meta: { loading: false, toast: false },
    })
    return response.data
  }

  return { getAllDishes, likeDish, unlikeDish }
}
