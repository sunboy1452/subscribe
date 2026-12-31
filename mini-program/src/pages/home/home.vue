<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useMiniProgramAuthApi } from '@/api/useMiniProgramAuthApi'
import DishImage from '@/components/DishImage.vue'
import MiniShell from '@/components/MiniShell.vue'
import { announcements, initialMessages } from '@/data/demo'
import { useMenuStore } from '@/stores/menu'
import { useOrderStore, type FoodOrder } from '@/stores/order'
import { useProductTypeStore } from '@/stores/productTypes'
import { useSystemConfigurationStore } from '@/stores/systemConfiguration'
import { useUserStore } from '@/stores/user'
import { formatMoney } from '@/common/order-utils'

const orderStore = useOrderStore()
const configurationStore = useSystemConfigurationStore()
const userStore = useUserStore()
const menuStore = useMenuStore()
const productTypeStore = useProductTypeStore()
const miniProgramAuthApi = useMiniProgramAuthApi()
const noticeAutoplay = ref(true)
const profileLoading = ref(false)
const recentOrdersLoading = ref(false)
const now = new Date()
const weekDays = ['日', '一', '二', '三', '四', '五', '六']
const greeting = now.getHours() < 11 ? '早上好' : now.getHours() < 13 ? '中午好' : now.getHours() < 18 ? '下午好' : '晚上好'
const dateLabel = `${now.getMonth() + 1}月${now.getDate()}日 周${weekDays[now.getDay()]}`
const unreadCount = computed(() => initialMessages.filter(message => message.unread).length)
const todayDishes = computed(() => menuStore.items.slice(0, 6))
const recentOrders = computed(() => {
  const now = Date.now()
  const cutoff = now - 3 * 24 * 60 * 60 * 1000
  return orderStore.orders
    .filter((order) => {
      const createdAt = Date.parse(order.createdAtInstant)
      return Number.isFinite(createdAt) && createdAt >= cutoff && createdAt <= now
    })
    .sort((left, right) => Date.parse(right.createdAtInstant) - Date.parse(left.createdAtInstant))
})

onShow(() => {
  void productTypeStore.load()
  void configurationStore.load().then(() => {
    if (configurationStore.configuration.onlineOrderingEnabled)
      return menuStore.loadPublishedMenu(configurationStore.mealPeriodForNow())
  })
  void loadRecentOrders()
  void refreshCurrentUser()
})

function open(path: string) { uni.navigateTo({ url: path }) }
function openOrdering() {
  open(configurationStore.configuration.onlineOrderingEnabled ? '/pages/order/order' : '/pages/recipes/recipes')
}
function openAnnouncements() { open('/pages/messages/messages?filter=announcement') }

async function loadRecentOrders() {
  recentOrdersLoading.value = true
  try {
    await orderStore.fetchOrders()
  }
  catch {
    orderStore.orders = []
  }
  finally {
    recentOrdersLoading.value = false
  }
}

function orderTimeLabel(value: string) {
  const createdAt = new Date(value)
  if (Number.isNaN(createdAt.getTime())) return ''
  return `${createdAt.getMonth() + 1}月${createdAt.getDate()}日 ${String(createdAt.getHours()).padStart(2, '0')}:${String(createdAt.getMinutes()).padStart(2, '0')}`
}

function orderItemsLabel(items: { name: string; quantity: number }[]) {
  return items.map(item => `${item.name} ×${item.quantity}`).join('、')
}

function mealLabel(period: FoodOrder['mealPeriod']) {
  return period === 'BREAKFAST' ? '早餐' : period === 'LUNCH' ? '中餐' : period === 'DINNER' ? '晚餐' : '夜宵'
}

async function refreshCurrentUser() {
  if (profileLoading.value)
    return

  profileLoading.value = true
  try {
    const currentUser = await miniProgramAuthApi.currentUser()
    userStore.setCurrentUser(currentUser)
  }
  catch {
    // Keep the last known user profile if refresh is temporarily unavailable.
  }
  finally {
    profileLoading.value = false
  }
}
</script>

<template>
  <MiniShell :title="greeting" :subtitle="`${dateLabel} · ${menuStore.published ? '今日菜单已发布' : '今日菜单待发布'}`" active-tab="home" show-nav>
    <template #header-action>
      <view class="header-message-wrap">
        <button class="header-message-button" hover-class="header-message-hover" aria-label="打开消息通知" @click="open('/pages/messages/messages')">
          <u-icon class="message-icon" name="chat-fill" size="40" color="#8f5b3c" aria-hidden="true" />
        </button>
        <text v-if="unreadCount" class="message-badge">{{ unreadCount }}</text>
      </view>
    </template>

    <view class="hero">
      <view class="hero-copy">
        <text class="eyebrow">今日供应菜单</text>
        <text class="hero-title">吃得好，工作更有劲</text>
        <text class="hero-desc">新鲜现做 · 每日好味道</text>
        <view v-if="configurationStore.configuration.onlineOrderingEnabled" class="hero-button" @click="openOrdering">现在点餐 <text>→</text></view>
      </view>
      <view class="hero-art-wrap"><text class="hero-art">🍱</text></view>
    </view>

    <view class="announcement-strip surface">
      <view class="announcement-label"><view class="announcement-dot" /><text>公告</text></view>
      <swiper class="announcement-swiper" vertical circular :autoplay="noticeAutoplay" :interval="4000" :duration="450">
        <swiper-item v-for="notice in announcements" :key="notice.title">
          <view class="announcement-item" role="button" :aria-label="`查看公告：${notice.title}`" @click="openAnnouncements">
            <text class="announcement-title">{{ notice.title }}</text>
            <text class="announcement-content">{{ notice.content }}</text>
          </view>
        </swiper-item>
      </swiper>
      <view class="announcement-toggle" role="button" :aria-label="noticeAutoplay ? '暂停公告滚动' : '播放公告滚动'" @click.stop="noticeAutoplay = !noticeAutoplay">{{ noticeAutoplay ? 'Ⅱ' : '▶' }}</view>
      <text class="announcement-arrow" @click="openAnnouncements">›</text>
    </view>

    <view class="quick-grid" :class="{ 'ordering-disabled': !configurationStore.configuration.onlineOrderingEnabled }">
      <view v-if="configurationStore.configuration.onlineOrderingEnabled" class="quick-card surface" @click="openOrdering"><view class="quick-icon"><text>♨</text></view><text class="quick-title">点餐</text><text class="quick-note">浏览今日菜品</text></view>
      <view class="quick-card surface" @click="open('/pages/reserve/reserve')"><view class="quick-icon"><text>▦</text></view><text class="quick-title">预约</text><text class="quick-note">理发 · 洗车预约</text></view>
      <view class="quick-card surface" @click="open('/pages/recipes/recipes')"><view class="quick-icon"><text>▤</text></view><text class="quick-title">所有菜品</text><text class="quick-note">浏览已上架菜品</text></view>
    </view>

    <view class="section-card surface">
      <view class="section-head"><text>今日菜品</text><text class="more" @click="openOrdering">查看全部 ›</text></view>
      <view class="dish-grid">
        <view v-for="dish in todayDishes" :key="dish.id" class="dish-card" @click="openOrdering">
          <DishImage class="dish-image" :image-url="dish.imageUrl" :category-image-url="productTypeStore.imageFor(dish.category)" :category="dish.category" />
          <view class="dish-info"><text class="dish-name">{{ dish.name }}</text></view>
        </view>
      </view>
      <view v-if="!menuStore.loading && !todayDishes.length" class="menu-empty">{{ menuStore.error || (menuStore.published ? '今日菜单暂无可供应菜品。' : '今日菜单尚未发布。') }}</view>
      <view class="all-dishes" @click="openOrdering">{{ configurationStore.configuration.onlineOrderingEnabled ? '更多菜品，请到点餐页查看' : '浏览全部菜品' }} <view class="all-dishes-chevron" aria-hidden="true" /></view>
    </view>

    <view class="recent-section surface" @click="open('/pages/orders/orders')">
      <view class="section-head recent-head"><text>最近订单</text><text class="recent-range">近 3 天 · 最新在前</text><text class="more">›</text></view>
      <view v-if="recentOrdersLoading" class="recent-empty">正在加载订单…</view>
      <view v-else-if="recentOrders.length" class="recent-list">
        <view v-for="order in recentOrders" :key="order.id" class="recent-order">
          <view class="recent-icon">🍜</view>
          <view class="recent-copy">
            <text class="recent-meal">{{ mealLabel(order.mealPeriod) }} · 取餐 {{ order.pickupTime }}</text>
            <text class="recent-date">{{ orderTimeLabel(order.createdAtInstant) }}</text>
            <text class="recent-items">{{ orderItemsLabel(order.items) }}</text>
          </view>
          <view class="recent-end"><text class="recent-status">{{ order.status }}</text><text class="recent-total">¥{{ formatMoney(order.total) }}</text></view>
        </view>
      </view>
      <view v-else class="recent-empty">最近 3 天没有订单</view>
    </view>
  </MiniShell>
</template>

<style lang="scss" scoped>
.hero { display:flex; align-items:center; justify-content:space-between; min-height:240rpx; padding:24rpx 28rpx; border-radius:30rpx; background:linear-gradient(120deg,#ffe8c8,#fff0dc 70%,#fff5e8); overflow:hidden; }
.hero-copy { display:flex; flex:1; flex-direction:column; align-items:flex-start; gap:7rpx; min-width:0; }.eyebrow { color:#8d4c24; font-size:20rpx; }.hero-title { color:#542f1c; font-size:34rpx; font-weight:750; }.hero-desc { color:#9b704f; font-size:20rpx; }.hero-button { margin-top:4rpx; padding:10rpx 17rpx; border-radius:999rpx; background:#da5415; color:#fff; font-size:20rpx; }.hero-button text { margin-left:8rpx; }.hero-art-wrap { display:flex; align-items:center; justify-content:center; width:180rpx; height:170rpx; flex:none; margin-left:8rpx; border-radius:50%; background:radial-gradient(ellipse,#ffe1b2 0%,rgba(255,225,178,.1) 70%); }.hero-art { font-size:105rpx; }
.header-message-wrap { position:relative; display:flex; flex:none; align-items:center; justify-content:center; width:76rpx; height:76rpx; }.header-message-button { display:flex; flex:none; align-items:center; justify-content:center; width:76rpx; height:76rpx; padding:0; border:1rpx solid #ead4bf; border-radius:50%; background:#fffdf7; box-shadow:0 6rpx 18rpx rgba(114,66,34,.14); color:#da5415; line-height:1; }.header-message-button::after { border:0; }.header-message-hover { background:#fff0e3; opacity:.85; }.message-icon { display:block; line-height:1; }.message-badge { position:absolute; z-index:2; top:-5rpx; right:-5rpx; display:flex; align-items:center; justify-content:center; min-width:30rpx; height:30rpx; padding:0 6rpx; border:2rpx solid #fffdf7; border-radius:999rpx; background:#d84a3c; color:#fff; font-size:17rpx; line-height:1; }
.announcement-strip { display:flex; align-items:center; gap:12rpx; min-height:84rpx; margin-top:16rpx; padding:10rpx 15rpx; border:1rpx solid #f0dfd0; background:#fffdf7; }.announcement-label { display:flex; align-items:center; gap:8rpx; flex:none; color:#93551f; font-size:19rpx; font-weight:700; }.announcement-dot { width:12rpx; height:12rpx; border-radius:50%; background:#a96b28; }.announcement-swiper { flex:1; min-width:0; height:68rpx; }.announcement-item { display:flex; flex-direction:column; justify-content:center; gap:3rpx; height:68rpx; min-width:0; }.announcement-title,.announcement-content { display:block; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }.announcement-title { color:#39251e; font-size:18rpx; font-weight:650; }.announcement-content { color:#94877d; font-size:16rpx; }.announcement-toggle { display:flex; align-items:center; justify-content:center; width:40rpx; height:40rpx; flex:none; border-radius:50%; background:#f9e9d2; color:#9b6427; font-size:16rpx; }.announcement-arrow { flex:none; color:#8c7563; font-size:30rpx; line-height:1; }
.quick-grid { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:14rpx; margin-top:20rpx; }.quick-card { display:flex; min-width:0; flex-direction:column; align-items:center; padding:20rpx 7rpx 18rpx; }.quick-icon { display:flex; align-items:center; justify-content:center; width:68rpx; height:68rpx; margin-bottom:8rpx; border-radius:50%; background:#fbe7c5; color:#9b5e23; }.quick-icon text { font-size:36rpx; line-height:1; }.quick-title { color:#4d3829; font-size:24rpx; font-weight:700; }.quick-note { margin-top:4rpx; color:#9a8e83; font-size:16rpx; white-space:nowrap; }
.quick-grid.ordering-disabled { grid-template-columns:repeat(2,minmax(0,1fr)); }
.section-card { margin-top:20rpx; padding:18rpx; border:1rpx solid #f1e5da; background:#fffdf7; }.section-head { display:flex; align-items:center; justify-content:space-between; margin:0 2rpx 14rpx; color:#39251e; font-size:27rpx; font-weight:700; }.more { color:#9b7355; font-size:20rpx; font-weight:400; }.dish-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12rpx; }.dish-card { display:flex; align-items:center; gap:10rpx; min-width:0; min-height:112rpx; padding:9rpx; border:1rpx solid #f0e4d9; border-radius:20rpx; background:#fffdf7; }.dish-image { width:92rpx; height:92rpx; flex:none; border-radius:15rpx; }.dish-info { display:flex; flex:1; align-items:center; min-width:0; }.dish-name { display:block; width:100%; overflow:hidden; color:#4c3628; font-size:21rpx; font-weight:600; text-overflow:ellipsis; white-space:nowrap; }.menu-empty { padding:24rpx 10rpx; color:#76665a; text-align:center; font-size:18rpx; }.all-dishes { display:flex; align-items:center; justify-content:center; gap:10rpx; min-height:34rpx; margin-top:12rpx; color:#897c71; font-size:18rpx; }.all-dishes-chevron { width:10rpx; height:10rpx; flex:none; margin-top:-6rpx; border-right:2rpx solid #9f8d7d; border-bottom:2rpx solid #9f8d7d; transform:rotate(45deg); }
.recent-section { margin-top:16rpx; padding:18rpx; border:1rpx solid #f1e5da; background:#fffdf7; }.recent-head { margin-bottom:12rpx; }.recent-range { margin-left:auto; margin-right:10rpx; color:#a18e7f; font-size:16rpx; font-weight:400; }.recent-list { display:flex; flex-direction:column; gap:10rpx; }.recent-order { display:flex; align-items:center; gap:13rpx; min-height:92rpx; padding:12rpx 14rpx; border:1rpx solid #f0e4d9; border-radius:19rpx; background:#fffdf7; }.recent-icon { display:flex; align-items:center; justify-content:center; width:58rpx; height:58rpx; flex:none; border-radius:18rpx; background:#faecd9; font-size:30rpx; }.recent-copy { display:flex; flex:1; flex-direction:column; gap:4rpx; min-width:0; }.recent-meal { color:#39251e; font-size:21rpx; font-weight:650; }.recent-date { color:#a4998f; font-size:16rpx; }.recent-items { display:block; overflow:hidden; color:#776359; font-size:17rpx; text-overflow:ellipsis; white-space:nowrap; }.recent-end { display:flex; flex:none; flex-direction:column; align-items:flex-end; gap:6rpx; }.recent-status { color:#9a704e; font-size:16rpx; }.recent-total { color:#da5415; font-size:20rpx; font-weight:700; }.recent-empty { padding:25rpx 10rpx; color:#95877c; text-align:center; font-size:19rpx; }
</style>
