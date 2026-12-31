<script setup lang="ts">
import { computed, ref } from 'vue'
import { onHide, onShow } from '@dcloudio/uni-app'
import MiniShell from '@/components/MiniShell.vue'
import { useOrderStore } from '@/stores/order'
import { formatMoney } from '@/common/order-utils'

const store = useOrderStore()
const tab = ref('待处理')
const activeOrders = computed(() => store.orders.filter(order => ['待备餐', '备餐中', '已备餐'].includes(order.status)))
const pendingOrders = computed(() => activeOrders.value.filter(order => tab.value === '待处理' ? order.status !== '已备餐' : order.status === '已备餐'))
let refreshTimer: ReturnType<typeof setInterval> | null = null
let refreshingOrders = false
async function refreshOrders() {
  if (refreshingOrders) return
  refreshingOrders = true
  try {
    await store.fetchWorkbenchOrders()
  } catch (error) {
    uni.showToast({ title: error instanceof Error ? error.message : '订单队列加载失败。', icon: 'none' })
  } finally {
    refreshingOrders = false
  }
}
onShow(() => {
  refreshOrders()
  void store.fetchReservations().catch(() => {})
  if (refreshTimer) clearInterval(refreshTimer)
  refreshTimer = setInterval(refreshOrders, 15000)
})
onHide(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  refreshTimer = null
})
async function advance(id: string, status: '备餐中' | '已备餐' | '已完成') {
  try {
    await store.updateOrderStatus(id, status)
    uni.showToast({ title: `已更新为${status}`, icon: 'none' })
  } catch (error) {
    uni.showToast({ title: error instanceof Error ? error.message : '订单状态更新失败。', icon: 'none' })
  }
}
</script>

<template>
  <MiniShell title="员工工作台" subtitle="食堂 · 午餐运营" back>
    <view class="welcome surface"><view><text class="welcome-title">点餐备餐台</text><text class="welcome-sub">待处理订单按取餐时段排序 · 每 15 秒刷新</text></view><text class="chef">♨</text></view>
    <view class="metrics"><view class="metric surface"><text class="metric-value">{{ activeOrders.length }}</text><text class="metric-label">进行中订单</text></view><view class="metric surface"><text class="metric-value">{{ store.reservations.length }}</text><text class="metric-label">待服务预约</text></view><view class="metric surface"><text class="metric-value">{{ store.orders.filter(order => order.status === '已完成').length }}</text><text class="metric-label">已完成</text></view></view>
    <view class="queue-head"><text>订单队列</text><text class="queue-time">实时更新</text></view><view class="tabs"><text :class="{ active: tab === '待处理' }" @click="tab = '待处理'">待处理 {{ activeOrders.filter(order => order.status !== '已备餐').length }}</text><text :class="{ active: tab === '已备餐' }" @click="tab = '已备餐'">已备餐 {{ activeOrders.filter(order => order.status === '已备餐').length }}</text></view>
    <view v-if="pendingOrders.length" class="queue"><view v-for="order in pendingOrders" :key="order.id" class="queue-card surface"><view class="queue-card-head"><view><text class="queue-id">{{ order.id }}</text><text class="queue-date">{{ order.createdAt }} · 取餐 {{ order.pickupTime }}</text></view><text class="queue-status">{{ order.status }}</text></view><view class="queue-items">{{ order.items.map(item => `${item.name} ×${item.quantity}`).join('　') }}</view><view v-if="order.note" class="order-note">备注：{{ order.note }}</view><view class="queue-actions"><text class="total">¥{{ formatMoney(order.total) }}</text><view v-if="order.status === '待备餐'" class="action" @click="advance(order.id, '备餐中')">开始备餐</view><view v-else-if="order.status === '备餐中'" class="action" @click="advance(order.id, '已备餐')">完成备餐</view><view v-else class="action done" @click="advance(order.id, '已完成')">确认取餐</view></view></view></view>
    <view v-else class="empty surface"><text class="empty-mark">✓</text><text>当前没有待处理订单</text></view>
    <view class="queue-head"><text>近期预约</text><text class="queue-time">{{ store.reservations.length }} 项</text></view><view v-for="item in store.reservations.slice(0, 3)" :key="item.id" class="reservation surface"><text class="reservation-icon">◷</text><text class="reservation-name">{{ item.type }}</text><text class="reservation-time">{{ item.date }} {{ item.time }}</text><text class="reservation-state">{{ item.status }}</text></view>
  </MiniShell>
</template>

<style lang="scss" scoped>
.welcome { display:flex; align-items:center; justify-content:space-between; padding:24rpx; background:linear-gradient(120deg,#fff2e4,#fff2e4); }.welcome-title,.welcome-sub { display:block; }.welcome-title { font-size:27rpx; font-weight:700; }.welcome-sub { margin-top:6rpx; color:#776359; font-size:18rpx; }.chef { color:#8a5438; font-size:54rpx; }.metrics { display:flex; gap:12rpx; margin-top:15rpx; }.metric { display:flex; flex:1; flex-direction:column; align-items:center; gap:5rpx; padding:17rpx 4rpx; }.metric-value { color:#b5491c; font-size:27rpx; font-weight:700; }.metric-label { color:#877569; font-size:17rpx; }.queue-head { display:flex; justify-content:space-between; margin:26rpx 3rpx 13rpx; font-size:24rpx; font-weight:700; }.queue-time { color:#978679; font-size:17rpx; font-weight:400; }.tabs { display:flex; gap:20rpx; margin-bottom:14rpx; }.tabs text { padding:10rpx 15rpx; border-radius:999rpx; color:#776359; font-size:19rpx; }.tabs text.active { background:#fff2e4; color:#b5491c; font-weight:650; }.queue { display:flex; flex-direction:column; gap:13rpx; }.queue-card { padding:19rpx; }.queue-card-head { display:flex; justify-content:space-between; }.queue-id,.queue-date { display:block; }.queue-id { font-size:20rpx; font-weight:650; }.queue-date { margin-top:4rpx; color:#9d8b7d; font-size:16rpx; }.queue-status { color:#da5415; font-size:18rpx; }.queue-items { margin-top:15rpx; padding:13rpx; border-radius:14rpx; background:#fff2e4; font-size:19rpx; }.order-note { margin-top:8rpx; color:#827164; font-size:17rpx; }.queue-actions { display:flex; align-items:center; justify-content:space-between; margin-top:14rpx; }.total { color:#da5415; font-size:22rpx; font-weight:700; }.action { padding:11rpx 22rpx; border-radius:999rpx; background:var(--canteen-primary); color:white; font-size:18rpx; }.action.done { background:#fff2e4; color:#b5491c; }.empty { display:flex; flex-direction:column; align-items:center; gap:10rpx; padding:34rpx; color:#817164; font-size:19rpx; }.empty-mark { color:#da5415; font-size:36rpx; }.reservation { display:flex; align-items:center; gap:10rpx; margin-bottom:10rpx; padding:15rpx; font-size:17rpx; }.reservation-icon { color:#b5491c; font-size:23rpx; }.reservation-name { flex:1; font-weight:600; }.reservation-time { color:#776359; }.reservation-state { color:#b5491c; }
</style>
