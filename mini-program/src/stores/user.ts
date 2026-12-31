import type { DarkMode } from 'uview-pro/types/global'
import type { MiniProgramUserInfo } from '@/api/useMiniProgramAuthApi'
import { defineStore } from 'pinia'
import { useLocale, useTheme } from 'uview-pro'
import { ref } from 'vue'
import {
  invalidateAuthSession,
  markAuthSessionValidated,
  MINI_PROGRAM_TOKEN_EXPIRES_KEY,
  MINI_PROGRAM_TOKEN_KEY,
} from '@/common/auth-guard'

export const useUserStore = defineStore('user', () => {
  const userName = ref('')
  const isLoggedIn = ref(false)
  const accessToken = ref('')
  const currentUser = ref<MiniProgramUserInfo | null>(null)
  const preferences = ref({
    theme: 'light',
    language: 'zh-CN',
    notifications: true,
  })

  const { setDarkMode } = useTheme()
  const { setLocale } = useLocale()

  function login(name: string) {
    if (!name || !name.trim()) {
      throw new Error('用户名不能为空')
    }
    userName.value = name
    isLoggedIn.value = true
  }

  function logout() {
    isLoggedIn.value = false
    userName.value = ''
    accessToken.value = ''
    currentUser.value = null
    invalidateAuthSession()
  }

  function saveAccessToken(token: string, expiresAt?: string) {
    accessToken.value = token
    uni.setStorageSync(MINI_PROGRAM_TOKEN_KEY, token)
    if (expiresAt)
      uni.setStorageSync(MINI_PROGRAM_TOKEN_EXPIRES_KEY, expiresAt)
    else
      uni.removeStorageSync(MINI_PROGRAM_TOKEN_EXPIRES_KEY)
  }

  function setCurrentUser(user: MiniProgramUserInfo) {
    currentUser.value = user
    userName.value = user.name
    isLoggedIn.value = true
    markAuthSessionValidated()
  }

  function updateTheme(theme: DarkMode) {
    preferences.value.theme = theme
    try {
      setDarkMode(theme)
    }
    catch {
      // ignore if hook not available in runtime
    }
  }

  function setLanguage(locale: string) {
    preferences.value.language = locale
    try {
      setLocale(locale)
    }
    catch {
      // ignore
    }
  }

  function toggleNotifications() {
    preferences.value.notifications = !preferences.value.notifications
  }

  function clearData() {
    uni.clearStorage()
    userName.value = ''
    isLoggedIn.value = false
    accessToken.value = ''
    currentUser.value = null
    invalidateAuthSession()
    preferences.value = {
      theme: 'light',
      language: 'zh-CN',
      notifications: true,
    }
  }

  return {
    userName,
    isLoggedIn,
    accessToken,
    currentUser,
    preferences,
    login,
    logout,
    saveAccessToken,
    setCurrentUser,
    updateTheme,
    setLanguage,
    toggleNotifications,
    clearData,
  }
}, { persist: true })
