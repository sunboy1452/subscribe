import { defineStore } from 'pinia'
import { ref } from 'vue'
import { useProductTypeApi, type ProductTypeImage } from '@/api/useProductTypeApi'

export const useProductTypeStore = defineStore('product-types', () => {
  const productTypes = ref<ProductTypeImage[]>([])
  const api = useProductTypeApi()
  let loadPromise: Promise<void> | null = null

  function load() {
    if (loadPromise) return loadPromise
    loadPromise = (async () => {
      try {
        productTypes.value = await api.getProductTypes()
      }
      catch {
        productTypes.value = []
      }
      finally {
        loadPromise = null
      }
    })()
    return loadPromise
  }

  function imageFor(category: string) {
    return productTypes.value.find(type => type.name === category)?.imageUrl ?? null
  }

  return { productTypes, load, imageFor }
})
