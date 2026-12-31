<script setup lang="ts">
import { $u } from 'uview-pro'
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useMiniProgramAuthApi } from '@/api/useMiniProgramAuthApi'
import { clearPostLoginUrl, LOGIN_PAGE_URL } from '@/common/auth-guard'
import MiniShell from '@/components/MiniShell.vue'
import { useOrderStore } from '@/stores/order'
import { useUserStore } from '@/stores/user'

const store = useOrderStore()
const userStore = useUserStore()
const miniProgramAuthApi = useMiniProgramAuthApi()
const logoutLoading = ref(false)
const profile = computed(() => userStore.currentUser)
const displayName = computed(() => profile.value?.name || '登录查看个人信息')
const avatarText = computed(() => profile.value?.name?.slice(0, 1) || '未')
const accountDescription = computed(() => profile.value
  ? `${profile.value.userType} · ${profile.value.phone || '微信快捷登录'}`
  : '还未登录 · 登录后同步个人信息')

onShow(() => { void store.fetchReservations().catch(() => {}) })

function open(path: string) {
  uni.navigateTo({ url: path })
}

function confirmLogout() {
  if (logoutLoading.value) {
    return
  }

  uni.showModal({
    title: '退出登录',
    content: '退出后需要重新登录才能继续使用服务。',
    confirmText: '退出登录',
    confirmColor: $u.color.error,
    success: (result) => {
      if (result.confirm) {
        void logout()
      }
    },
  })
}

async function logout() {
  if (logoutLoading.value) {
    return
  }

  logoutLoading.value = true
  let serverSessionRevoked = true
  try {
    await miniProgramAuthApi.logout()
  }
  catch {
    serverSessionRevoked = false
  }
  finally {
    userStore.logout()
    clearPostLoginUrl()
    logoutLoading.value = false
  }

  uni.reLaunch({
    url: LOGIN_PAGE_URL,
    complete: () => {
      uni.showToast({
        title: serverSessionRevoked ? '已退出登录' : '已退出本机登录',
        icon: serverSessionRevoked ? 'success' : 'none',
      })
    },
  })
}

const shortcuts = [
  { icon: '▤', label: '我的订单', path: '/pages/orders/orders', tone: 'green' },
  { icon: '◷', label: '预约记录', path: '/pages/reserve/reserve', tone: 'orange' },
  { icon: '✉', label: '消息通知', path: '/pages/messages/messages', tone: 'blue' },
  { icon: '▦', label: '员工工作台', path: '/pages/workbench/workbench', tone: 'green' },
]
</script>

<template>
  <MiniShell title="个人中心" subtitle="园区员工服务" active-tab="me" show-nav>
    <view class="profile surface"><image v-if="profile?.avatar" class="avatar avatar-image" :src="profile.avatar" mode="aspectFill" /><view v-else class="avatar">{{ avatarText }}</view><view class="profile-info"><text class="name">{{ displayName }}</text><text class="department">{{ accountDescription }}</text><text v-if="profile" class="employee-id">用户编号  {{ profile.id }}</text></view><text class="profile-mark">✦</text></view>
    <view class="stats surface"><view><text class="stat-number">{{ store.orders.length }}</text><text class="stat-label">累计订单</text></view><view class="divider" /><view><text class="stat-number">{{ store.reservations.length }}</text><text class="stat-label">我的预约</text></view><view class="divider" /><view><text class="stat-number">4</text><text class="stat-label">服务积分</text></view></view>
    <view class="section-head"><text>常用服务</text><text class="muted">便捷入口</text></view>
    <view class="shortcut-list surface"><view v-for="item in shortcuts" :key="item.label" class="shortcut" @click="open(item.path)"><text class="shortcut-icon" :class="item.tone">{{ item.icon }}</text><text class="shortcut-label">{{ item.label }}</text><text class="arrow">›</text></view></view>
    <view class="latest surface" @click="open('/pages/orders/orders')"><view class="latest-head"><text>最近订单</text><text class="muted">全部订单 ›</text></view><view v-if="store.orders[0]" class="latest-row"><view><text class="latest-id">{{ store.orders[0].id }}</text><text class="latest-detail">{{ store.orders[0].items.map(item => item.name).join('、') }}</text></view><view class="latest-state">{{ store.orders[0].status }}</view></view></view>
    <view class="service-foot">园区食堂 · 用餐服务中心</view>
    <button
      v-if="userStore.isLoggedIn"
      class="logout-button"
      :disabled="logoutLoading"
      hover-class="logout-button-hover"
      aria-label="退出登录"
      @click="confirmLogout"
    >
      {{ logoutLoading ? '正在退出…' : '退出登录' }}
    </button>
  </MiniShell>
</template>

<style lang="scss" scoped>
.profile { display:flex; align-items:center; gap:20rpx; padding:28rpx; background:linear-gradient(120deg,#fff2e4,#fff2e4); }.avatar { display:flex; align-items:center; justify-content:center; width:96rpx; height:96rpx; border-radius:50%; background:#e7c2a5; color:#c9420b; font-size:38rpx; font-weight:700; }.avatar-image { flex:none; }.profile-info { display:flex; flex:1; flex-direction:column; gap:5rpx; }.name { font-size:30rpx; font-weight:700; }.department,.employee-id { color:#776359; font-size:19rpx; }.profile-mark { align-self:flex-start; color:#da5415; font-size:28rpx; }.stats { display:flex; align-items:center; justify-content:space-around; margin-top:16rpx; padding:20rpx 8rpx; }.stats > view:not(.divider) { display:flex; flex-direction:column; align-items:center; gap:4rpx; }.stat-number { color:#b5491c; font-size:27rpx; font-weight:700; }.stat-label,.muted { color:#776359; font-size:18rpx; }.divider { width:1rpx; height:48rpx; background:#f5eee7; }.section-head { display:flex; justify-content:space-between; margin:27rpx 4rpx 14rpx; font-size:25rpx; font-weight:700; }.shortcut-list { padding:0 22rpx; }.shortcut { display:flex; align-items:center; gap:16rpx; min-height:82rpx; border-bottom:1rpx solid #f5eee7; }.shortcut:last-child { border:0; }.shortcut-icon { display:flex; align-items:center; justify-content:center; width:44rpx; height:44rpx; border-radius:14rpx; font-size:23rpx; }.green { background:#fff2e4; color:#b5491c; }.orange { background:#fff2e4; color:#da5415; }.blue { background:#fff2e4; color:#b5491c; }.shortcut-label { flex:1; font-size:22rpx; }.arrow { color:#b0a194; font-size:32rpx; }.latest { margin-top:18rpx; padding:21rpx; }.latest-head,.latest-row { display:flex; justify-content:space-between; align-items:center; }.latest-head { font-size:23rpx; font-weight:650; }.latest-row { margin-top:17rpx; align-items:flex-start; }.latest-id,.latest-detail { display:block; }.latest-id { font-size:20rpx; }.latest-detail { max-width:430rpx; margin-top:5rpx; color:#87766a; font-size:17rpx; }.latest-state { color:#71804f; font-size:19rpx; }.service-foot { padding:26rpx; color:#a08e7f; text-align:center; font-size:17rpx; }
.logout-button { width:100%; margin:0 0 24rpx; padding:20rpx 0; border:1rpx solid var(--u-type-error); border-radius:20rpx; color:var(--u-white-color); background:var(--u-type-error); font-size:22rpx; line-height:1.4; }.logout-button-hover { background:var(--u-type-error-dark); }.logout-button[disabled] { opacity:.6; }
.gold { background:#fff2e4; color:#b5491c; }
</style>
