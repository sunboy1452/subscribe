<script setup lang="ts">
import { computed } from 'vue'
import { useSystemConfigurationStore } from '@/stores/systemConfiguration'

const props = defineProps<{ active: string }>()
const configurationStore = useSystemConfigurationStore()

const items = [
  { id: 'home', label: '首页', icon: 'home', activeIcon: 'home-fill', path: '/pages/home/home' },
  { id: 'order', label: '点餐', icon: 'shopping-cart', activeIcon: 'shopping-cart-fill', path: '/pages/order/order' },
  { id: 'reserve', label: '预约', icon: 'calendar', activeIcon: 'calendar-fill', path: '/pages/reserve/reserve' },
  { id: 'me', label: '我的', icon: 'account', activeIcon: 'account-fill', path: '/pages/me/me' },
] as const
const visibleItems = computed(() => items.filter(item => item.id !== 'order' || configurationStore.configuration.onlineOrderingEnabled))

let navigationPending = false

function openPage(path: string) {
  if (navigationPending)
    return

  const pages = getCurrentPages()
  const currentRoute = pages[pages.length - 1]?.route
  if (currentRoute === path.replace(/^\/+/, ''))
    return

  navigationPending = true
  uni.redirectTo({
    url: path,
    complete: () => {
      navigationPending = false
    },
  })
}
</script>

<template>
  <view class="bottom-nav" role="tablist" aria-label="主导航">
    <view
      v-for="item in visibleItems"
      :key="item.id"
      class="nav-item"
      :class="{ selected: props.active === item.id }"
      role="tab"
      :aria-selected="props.active === item.id"
      :aria-label="item.label"
      hover-class="nav-item-hover"
      @click="openPage(item.path)"
    >
      <view class="nav-icon-wrap">
        <u-icon
          :name="props.active === item.id ? item.activeIcon : item.icon"
          :color="props.active === item.id ? 'var(--canteen-gold)' : 'var(--canteen-muted)'"
          size="42"
        />
      </view>
      <text class="nav-label">{{ item.label }}</text>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.bottom-nav {
  position: relative;
  z-index: 10;
  display: flex;
  flex: none;
  align-items: center;
  min-height: 108rpx;
  padding: 8rpx 16rpx calc(8rpx + env(safe-area-inset-bottom));
  border-top: 1rpx solid var(--canteen-border);
  background: var(--canteen-surface);
  box-shadow: 0 -8rpx 24rpx rgba(91, 58, 39, .06);
  box-sizing: content-box;
}
.nav-item {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-width: 0;
  min-height: 92rpx;
  gap: 3rpx;
  color: var(--canteen-muted);
}
.nav-icon-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72rpx;
  height: 48rpx;
  border-radius: 24rpx;
  transition: background-color .18s ease;
}
.nav-item.selected { color: var(--canteen-gold); }
.nav-item.selected .nav-icon-wrap { background: var(--canteen-gold-light); }
.nav-label { font-size: 21rpx; line-height: 1.3; }
.nav-item.selected .nav-label { font-weight: 700; }
.nav-item-hover { opacity: .72; }
</style>
