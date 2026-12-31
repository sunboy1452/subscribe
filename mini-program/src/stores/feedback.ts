import { defineStore } from 'pinia'
import { ref } from 'vue'

export type FeedbackCategory = '菜品建议' | '服务体验' | '环境卫生' | '其他'

export interface FeedbackEntry {
  id: string
  category: FeedbackCategory
  content: string
  anonymous: boolean
  submitter?: string
  createdAt: string
  status: '待处理'
}

export const useFeedbackStore = defineStore('canteen-feedback', () => {
  const entries = ref<FeedbackEntry[]>([])

  function submitFeedback(input: {
    category: FeedbackCategory
    content: string
    anonymous: boolean
    submitter?: string
  }) {
    const content = input.content.trim()
    if (!content)
      return null

    const now = new Date()
    const entry: FeedbackEntry = {
      id: `F${now.getTime().toString(36)}`,
      category: input.category,
      content,
      anonymous: input.anonymous,
      submitter: input.anonymous ? undefined : input.submitter?.trim() || '园区员工',
      createdAt: `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`,
      status: '待处理',
    }

    entries.value.unshift(entry)
    return entry
  }

  return { entries, submitFeedback }
}, { persist: true })
