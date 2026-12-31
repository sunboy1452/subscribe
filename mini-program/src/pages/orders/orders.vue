<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import MiniShell from '@/components/MiniShell.vue'
import { useOrderStore, type OrderStatus } from '@/stores/order'
import { formatItemTotal, formatMoney } from '@/common/order-utils'

const store = useOrderStore()
const filter = ref('全部')
const filters = ['全部', '待备餐', '备餐中', '已备餐', '已完成', '已取消']
const visibleOrders = computed(() => filter.value === '全部' ? store.orders : store.orders.filter(order => order.status === filter.value))
onShow(() => { void store.fetchOrders().catch(error => uni.showToast({ title: error instanceof Error ? error.message : '订单加载失败。', icon: 'none' })) })
async function cancel(id: string) {
  try {
    await store.cancelOrder(id)
    uni.showToast({ title: '订单已取消，库存已退回。', icon: 'none' })
  } catch (error) {
    uni.showToast({ title: error instanceof Error ? error.message : '取消订单失败。', icon: 'none' })
  }
}
function statusTone(status: OrderStatus) { return ['已完成', '已备餐'].includes(status) ? 'done' : status === '已取消' ? 'cancelled' : 'pending' }
function goToOrdering() { void uni.redirectTo({ url: '/pages/order/order' }) }
function cancellationSummary(source: 'USER' | 'MERCHANT' | 'SYSTEM' | null, note: string) {
  const label = source === 'MERCHANT' ? '商户取消' : source === 'USER' ? '用户取消' : source === 'SYSTEM' ? '系统取消' : '取消来源未记录'
  return note.trim() ? `${label}：${note.trim()}` : label
}
</script>

<template>
  <MiniShell title="我的订单" subtitle="订单进度与历史记录" back>
    <scroll-view class="filters" scroll-x :enhanced="true" :show-scrollbar="false" role="tablist" aria-label="订单状态筛选">
      <view class="filter-list">
        <view v-for="item in filters" :key="item" class="filter" :class="{ active: filter === item }" role="tab" :aria-selected="filter === item" @click="filter = item">{{ item }}</view>
      </view>
    </scroll-view>
    <view v-if="visibleOrders.length" class="order-list"><view v-for="order in visibleOrders" :key="order.id" class="order-card surface"><view class="order-head"><text class="order-id">{{ order.id }}</text><text class="status" :class="statusTone(order.status)">{{ order.status }}</text></view><text class="order-date">{{ order.createdAt }} · 取餐时段 {{ order.pickupTime }}</text><view v-for="item in order.items" :key="item.id" class="order-item"><text>{{ item.name }} <text class="muted">× {{ item.quantity }}</text></text><text>¥{{ formatItemTotal(item.price, item.quantity) }}</text></view><view v-if="order.status === '已取消' && order.cancellationNote?.trim()" class="cancellation-info">{{ cancellationSummary(order.cancellationSource, order.cancellationNote) }}</view><view class="order-foot"><text>共 {{ order.items.reduce((count, item) => count + item.quantity, 0) }} 件　合计 <text class="price">¥{{ formatMoney(order.total) }}</text></text><view v-if="order.canCancel" class="cancel" @click="cancel(order.id)">取消订单</view><text v-else-if="order.status === '待备餐'" class="cancel-disabled">不可取消</text><view v-else class="reorder" @click="goToOrdering">再来一单</view></view></view></view>
    <view v-else class="empty surface"><text class="empty-icon">☘</text><text>这里还没有相关订单</text><text class="browse" @click="goToOrdering">去点餐</text></view>
  </MiniShell>
</template>

<style lang="scss" scoped>
.filters { white-space:nowrap; margin-bottom:18rpx; }.filter { display:inline-block; margin-right:12rpx; padding:12rpx 17rpx; border-radius:999rpx; background:#fff; color:#788b80; font-size:19rpx; }.filter.active { background:var(--canteen-primary); color:#fff; }.order-list { display:flex; flex-direction:column; gap:15rpx; }.order-card { padding:21rpx; }.order-head,.order-foot { display:flex; align-items:center; justify-content:space-between; }.order-id { font-size:20rpx; font-weight:650; }.status { font-size:19rpx; }.pending { color:#da5415; }.done { color:#c9420b; }.cancelled { color:#928176; }.order-date { display:block; margin:8rpx 0 14rpx; color:#978679; font-size:17rpx; }.order-item { display:flex; justify-content:space-between; padding:10rpx 0; border-top:1rpx solid #f5eee7; font-size:20rpx; }.muted { color:#948274; }.order-foot { margin-top:13rpx; padding-top:14rpx; border-top:1rpx solid #f5eee7; font-size:18rpx; }.price { color:#da5415; font-size:23rpx; font-weight:700; }.cancel,.reorder { padding:9rpx 17rpx; border:1rpx solid #ede5dd; border-radius:999rpx; color:#75655a; font-size:18rpx; }.reorder { border-color:var(--canteen-primary); color:var(--canteen-primary); }.empty { display:flex; flex-direction:column; align-items:center; gap:12rpx; padding:60rpx 20rpx; color:#776359; font-size:21rpx; }.empty-icon { color:#b5491c; font-size:60rpx; }.browse { padding:11rpx 27rpx; border-radius:999rpx; background:var(--canteen-primary); color:#fff; }
.filters { display:block; width:100%; margin-bottom:20rpx; white-space:nowrap; }
.filter-list { display:flex; align-items:center; gap:12rpx; padding:2rpx 1rpx 8rpx; }
.filter { display:flex; flex:none; align-items:center; justify-content:center; min-width:78rpx; min-height:62rpx; padding:0 20rpx; border:1rpx solid #efe2d7; border-radius:999rpx; background:#fffdf7; color:#76675b; font-size:19rpx; line-height:1; }
.filter.active { border-color:#da5415; background:#da5415; color:#fff; font-weight:650; box-shadow:0 5rpx 12rpx rgba(169,79,50,.2); }
.cancel-disabled { color:#a18d7b; font-size:17rpx; }
.cancellation-info { display:flex; flex-direction:column; gap:5rpx; margin-top:12rpx; padding:12rpx 14rpx; border-radius:12rpx; background:#fff7f2; color:#87513a; font-size:18rpx; line-height:1.5; }
</style>
