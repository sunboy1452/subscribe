import { defineStore } from 'pinia'
import { ref } from 'vue'
import { useMenuApi, type PublishedMenuProduct } from '@/api/useMenuApi'
import { useProductApi, type AllDishProduct } from '@/api/useProductApi'
import type { MealPeriod } from '@/api/useSystemConfigurationApi'
import { menuItems as visualExamples, type MenuItem } from '@/data/demo'

function localDateString(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function toMenuItem(product: PublishedMenuProduct): MenuItem {
  const example = visualExamples.find(item => item.name === product.name)
  return {
    id: product.id,
    name: product.name,
    description: product.description || `${product.category} · 今日供应`,
    price: product.price,
    stock: product.stock,
    category: product.category,
    active: product.active,
    icon: product.category === '汤品' ? '🍵' : product.category === '素菜' ? '🥦' : '🍲',
    tone: 'peach',
    imageIndex: example?.imageIndex ?? Math.abs(product.id) % 7,
    imageUrl: product.imageUrl,
    tag: product.tag || '',
  }
}

export const useMenuStore = defineStore('canteen-menu', () => {
  const likedDishes = ref<Record<number, boolean>>({})
  const likeCounts = ref<Record<number, number>>({})
  const likingDishes = ref<Record<number, boolean>>({})
  const items = ref<MenuItem[]>([])
  const published = ref(false)
  const loading = ref(false)
  const error = ref('')
  const date = ref('')
  const mealPeriod = ref<MealPeriod>('LUNCH')
  const menuApi = useMenuApi()
  const productApi = useProductApi()
  let menuLoadSequence = 0

  function isLiked(productId: number) {
    return Boolean(likedDishes.value[productId])
  }

  function likeCount(productId: number) {
    return likeCounts.value[productId] || 0
  }

  function isLiking(productId: number) {
    return Boolean(likingDishes.value[productId])
  }

  function syncLikeStates(products: Pick<AllDishProduct, 'id' | 'likeCount' | 'likedByCurrentUser'>[]) {
    const nextLiked: Record<number, boolean> = {}
    const nextCounts: Record<number, number> = {}
    products.forEach((product) => {
      nextLiked[product.id] = product.likedByCurrentUser
      nextCounts[product.id] = product.likeCount
    })
    likedDishes.value = nextLiked
    likeCounts.value = nextCounts
  }

  async function toggleLike(productId: number) {
    if (isLiking(productId)) return

    const previousLiked = isLiked(productId)
    const previousCount = likeCount(productId)
    likingDishes.value[productId] = true
    likedDishes.value[productId] = !previousLiked
    likeCounts.value[productId] = Math.max(0, previousCount + (previousLiked ? -1 : 1))
    try {
      const state = previousLiked
        ? await productApi.unlikeDish(productId)
        : await productApi.likeDish(productId)
      likedDishes.value[productId] = state.liked
      likeCounts.value[productId] = state.likeCount
    } catch (error) {
      likedDishes.value[productId] = previousLiked
      likeCounts.value[productId] = previousCount
      throw error
    } finally {
      delete likingDishes.value[productId]
    }
  }

  function loadPublishedMenu(requestedMealPeriod: MealPeriod = 'LUNCH') {
    const sequence = ++menuLoadSequence
    loading.value = true
    error.value = ''
    date.value = localDateString()
    mealPeriod.value = requestedMealPeriod
    return (async () => {
      try {
        const result = await menuApi.getPublishedMenu(date.value, requestedMealPeriod)
        if (sequence === menuLoadSequence) {
          published.value = result.published
          items.value = result.published ? result.items.map(toMenuItem) : []
        }
      }
      catch (loadError) {
        if (sequence === menuLoadSequence) {
          published.value = false
          items.value = []
          error.value = loadError instanceof Error ? loadError.message : '今日菜单加载失败。'
        }
      }
      finally {
        if (sequence === menuLoadSequence) loading.value = false
      }
    })()
  }

  return { likedDishes, likeCounts, likingDishes, items, published, loading, error, date, mealPeriod, isLiked, likeCount, isLiking, syncLikeStates, toggleLike, loadPublishedMenu }
}, { persist: true })
