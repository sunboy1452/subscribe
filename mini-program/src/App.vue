<script setup lang="ts">
import { onLaunch, onShow } from '@dcloudio/uni-app'
import {
  getCurrentPageUrl,
  isAuthSessionValidated,
  isLoginPage,
  requireLogin,
} from '@/common/auth-guard'

function buildLaunchUrl(options?: { path?: string, query?: Record<string, unknown> }) {
  const path = options?.path?.replace(/^\/+/, '')
  if (!path)
    return getCurrentPageUrl()

  const query = Object.entries(options?.query || {})
    .filter(([, value]) => value !== undefined && value !== null)
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`)
    .join('&')

  return `/${path}${query ? `?${query}` : ''}`
}

onLaunch((options) => {
  uni.setNavigationBarTitle({ title: '园区食堂' })
  const launchUrl = buildLaunchUrl(options)
  if (launchUrl && !isLoginPage(launchUrl) && !isAuthSessionValidated())
    requireLogin(launchUrl)
})

onShow(() => {
  const currentUrl = getCurrentPageUrl()
  if (currentUrl && !isLoginPage(currentUrl) && !isAuthSessionValidated())
    requireLogin(currentUrl)
})
</script>

<style lang="scss">
@import "uview-pro/index.scss";
@import "common/style.scss";
</style>
