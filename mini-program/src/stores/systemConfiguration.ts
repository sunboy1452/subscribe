import { defineStore } from 'pinia'
import { ref } from 'vue'
import { defaultSystemConfiguration, fetchSystemConfiguration, type MealPeriod, type SystemConfiguration } from '@/api/useSystemConfigurationApi'

export const useSystemConfigurationStore = defineStore('system-configuration', () => {
  const configuration = ref<SystemConfiguration>({ ...defaultSystemConfiguration })
  const loading = ref(false)
  let loadPromise: Promise<void> | null = null

  function load() {
    if (loadPromise) return loadPromise
    loading.value = true
    loadPromise = (async () => {
      try {
        configuration.value = await fetchSystemConfiguration()
      }
      catch {
        // Keep the existing default configuration when the service is unavailable.
      }
      finally {
        loading.value = false
        loadPromise = null
      }
    })()
    return loadPromise
  }

  function mealPeriodForNow(): MealPeriod {
    const mealOrder: MealPeriod[] = ['BREAKFAST', 'LUNCH', 'DINNER', 'LATE_NIGHT']
    const now = new Date()
    const currentMinutes = now.getHours() * 60 + now.getMinutes()
    const toMinutes = (value: string) => {
      const [hour, minute] = value.split(':').map(Number)
      return hour * 60 + minute
    }
    for (const period of mealOrder) {
      const range = configuration.value.mealPeriods[period]
      if (!range) continue
      const start = toMinutes(range.startTime)
      const end = toMinutes(range.endTime)
      if (start < end ? currentMinutes >= start && currentMinutes < end : currentMinutes >= start || currentMinutes < end)
        return period
    }
    return mealOrder.find(period => configuration.value.mealPeriods[period]) ?? 'LUNCH'
  }

  return { configuration, loading, load, mealPeriodForNow }
})
