<script setup lang="ts">
import { ref, useSlots } from 'vue'
import BottomNav from '@/components/BottomNav.vue'

const slots = useSlots()
const headerActionStyle = ref<Record<string, string>>({})

// #ifdef MP-WEIXIN
if (slots['header-action']) {
  const menuButton = uni.getMenuButtonBoundingClientRect()
  const { windowWidth } = uni.getWindowInfo()
  headerActionStyle.value = {
    paddingRight: `${windowWidth - menuButton.left + 12}px`,
  }
}
// #endif

withDefaults(defineProps<{
  title: string
  subtitle?: string
  activeTab?: string
  showNav?: boolean
  back?: boolean
}>(), {
  subtitle: '',
  activeTab: '',
  showNav: false,
  back: false,
})

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1)
    uni.navigateBack()
  else
    uni.redirectTo({ url: '/pages/home/home' })
}
</script>

<template>
  <view class="mini-shell">
    <u-status-bar background="transparent" />
    <view class="mini-header" :style="headerActionStyle">
      <view v-if="back" class="back-button" @click="goBack">‹</view>
      <view class="header-copy">
        <text class="mini-title">{{ title }}</text>
        <text v-if="subtitle" class="mini-subtitle">{{ subtitle }}</text>
      </view>
      <slot name="header-action" />
    </view>
    <scroll-view class="mini-body" scroll-y :enhanced="true" :show-scrollbar="false">
      <slot />
      <view class="body-tail" />
    </scroll-view>
    <slot name="footer" />
    <BottomNav v-if="showNav" :active="activeTab" />
  </view>
</template>

<style lang="scss" scoped>
.mini-shell {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100vh;
  overflow: hidden;
  background: linear-gradient(180deg, #ffedc4 0%, #fff5e8 17%, #ffffff 30%, #ffffff 100%);
}
.mini-header {
  display: flex;
  flex: none;
  align-items: center;
  min-height: 96rpx;
  padding: 0 36rpx 18rpx;
}
.header-copy { display: flex; flex: 1; flex-direction: column; gap: 4rpx; }
.mini-title { color: #39251e; font-size: 36rpx; font-weight: 700; }
.mini-subtitle { color: #776359; font-size: 22rpx; }
.back-button { width: 54rpx; color: #39251e; font-size: 56rpx; line-height: 56rpx; }
.mini-body { flex: 1; min-height: 0; padding: 0 32rpx; box-sizing: border-box; }
.body-tail { height: 34rpx; }
</style>
