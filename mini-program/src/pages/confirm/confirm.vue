<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { onHide, onShow } from '@dcloudio/uni-app'
import MiniShell from '@/components/MiniShell.vue'
import { useOrderStore } from '@/stores/order'
import { useSystemConfigurationStore } from '@/stores/systemConfiguration'
import { buildPickupSlots, formatItemTotal, formatMoney, isMealPeriodOpen } from '@/common/order-utils'

const store = useOrderStore()
const configurationStore = useSystemConfigurationStore()
const note = ref('')
const pickup = ref('')
const submitting = ref(false)
const nowTimestamp = ref(Date.now())
let clockTimer: ReturnType<typeof setInterval> | null = null
const mealLabels = { BREAKFAST: '早餐', LUNCH: '中餐', DINNER: '晚餐', LATE_NIGHT: '夜宵' } as const
const selectedMealRange = computed(() => configurationStore.configuration.mealPeriods[store.selectedMealPeriod])
const selectedMealOpen = computed(() => isMealPeriodOpen(selectedMealRange.value, new Date(nowTimestamp.value)))
onShow(() => {
  void configurationStore.load()
  nowTimestamp.value = Date.now()
  if (clockTimer) clearInterval(clockTimer)
  clockTimer = setInterval(() => { nowTimestamp.value = Date.now() }, 15000)
})
onHide(() => {
  if (clockTimer) clearInterval(clockTimer)
  clockTimer = null
})
const periods = computed(() => {
  if (!selectedMealOpen.value) return []
  return buildPickupSlots(selectedMealRange.value, new Date(nowTimestamp.value)).map(slot => slot.label)
})
watch(periods, value => { if (!value.includes(pickup.value)) pickup.value = value[0] ?? '' }, { immediate: true })
async function placeOrder() {
  nowTimestamp.value = Date.now()
  if (!configurationStore.configuration.onlineOrderingEnabled) {
    uni.showToast({ title: '在线点餐暂未开放。', icon: 'none' })
    return
  }
  if (!selectedMealOpen.value) {
    uni.showToast({ title: '当前不在点餐时段内，暂不可下单。', icon: 'none' })
    return
  }
  if (!pickup.value || submitting.value) return
  submitting.value = true
  try {
    const order = await store.submitOrder(note.value, pickup.value)
    if (!order) return
    uni.showToast({ title: '下单成功', icon: 'success' })
    setTimeout(() => uni.redirectTo({ url: '/pages/orders/orders' }), 500)
  } catch (error) {
    uni.showToast({ title: error instanceof Error ? error.message : '下单失败，请稍后重试。', icon: 'none', duration: 2600 })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <MiniShell title="确认订单" subtitle="请确认取餐信息" back>
    <view class="limit-reminder surface"><text class="reminder-title">限购提醒</text><text class="reminder-copy">每人每种菜品当天累计最多 {{ configurationStore.configuration.perUserProductLimit }} 份（跨餐次），每笔订单每种菜品最多 {{ configurationStore.configuration.perOrderProductLimit }} 份。下单前请核对每道菜的份数。</text></view>
    <view class="pickup surface"><text class="card-title">{{ mealLabels[store.selectedMealPeriod] }}取餐时间</text><view v-if="periods.length" class="periods"><text v-for="period in periods" :key="period" class="period" :class="{ active: pickup === period }" @click="pickup = period">{{ period }}</text></view><text v-else class="helper">{{ selectedMealOpen ? '当前餐次没有可选取餐时间' : '当前不在点餐时段内，暂不可下单' }}</text><text v-if="periods.length" class="helper">请在选定时段前往食堂取餐</text></view>
    <view class="items surface"><text class="card-title">订单菜品</text><view v-for="item in store.cartItems" :key="item.id" class="item-row"><text>{{ item.name }} <text class="muted">× {{ item.quantity }}</text></text><text>¥{{ formatItemTotal(item.price, item.quantity) }}</text></view><view class="sum-row"><text>合计</text><text class="sum">¥{{ formatMoney(store.cartTotal) }}</text></view></view>
    <view class="note-card surface"><text class="card-title">备注</text><textarea v-model="note" class="note-input" :maxlength="80" placeholder="口味偏好或取餐备注（选填）" /></view>
    <view class="pay-hint"><text class="check">✓</text><text>本项目为食堂预点单，到店取餐时付款</text></view>
    <view v-if="!configurationStore.loading && !configurationStore.configuration.onlineOrderingEnabled" class="closed-hint surface">在线点餐暂未开放，这笔订单暂时不能提交。</view>
    <template #footer><view class="confirm-bar"><view><text class="sum">¥{{ formatMoney(store.cartTotal) }}</text><text class="muted"> · {{ store.cartCount }} 份</text></view><view class="place-button" :class="{ disabled: !pickup || submitting || !configurationStore.configuration.onlineOrderingEnabled || !selectedMealOpen }" :aria-disabled="!pickup || submitting || !configurationStore.configuration.onlineOrderingEnabled || !selectedMealOpen" @click="placeOrder">{{ !configurationStore.configuration.onlineOrderingEnabled ? '暂未开放' : !selectedMealOpen ? '暂不可下单' : submitting ? '正在提交…' : '提交订单' }}</view></view></template>
  </MiniShell>
</template>

<style lang="scss" scoped>
.limit-reminder { display:flex; flex-direction:column; gap:8rpx; margin-bottom:18rpx; padding:20rpx 24rpx; border:1rpx solid #f0d7c7; background:#fff8f2; }.reminder-title { color:#9b4b30; font-size:22rpx; font-weight:700; }.reminder-copy { color:#796254; font-size:19rpx; line-height:1.55; }.pickup,.items,.note-card { padding:24rpx; margin-bottom:18rpx; }.card-title { display:block; margin-bottom:18rpx; font-size:25rpx; font-weight:700; }.periods { display:flex; flex-wrap:wrap; gap:12rpx; }.period { padding:12rpx 15rpx; border:1rpx solid #f5eee7; border-radius:14rpx; color:#75655a; font-size:19rpx; }.period.active { border-color:var(--canteen-primary); background:#fff2e4; color:var(--canteen-primary); }.helper,.muted { color:#948274; font-size:19rpx; }.helper { display:block; margin-top:15rpx; }.item-row,.sum-row { display:flex; justify-content:space-between; padding:13rpx 0; font-size:22rpx; }.item-row { border-bottom:1rpx solid #f5eee7; }.sum-row { margin-top:8rpx; font-weight:650; }.sum { color:#da5415; font-size:27rpx; font-weight:700; }.note-input { width:100%; min-height:110rpx; padding:14rpx; border-radius:16rpx; background:#fffdf7; font-size:20rpx; }.pay-hint { display:flex; align-items:center; gap:10rpx; color:#776359; font-size:18rpx; }.check { display:flex; align-items:center; justify-content:center; width:32rpx; height:32rpx; border-radius:50%; background:#fff2e4; color:var(--canteen-primary); }.confirm-bar { display:flex; align-items:center; justify-content:space-between; padding:18rpx 30rpx calc(18rpx + env(safe-area-inset-bottom)); background:#fff; }.place-button { padding:17rpx 48rpx; border-radius:999rpx; background:var(--canteen-primary); color:white; font-size:23rpx; font-weight:650; }.place-button.disabled { opacity:.45; }
.place-button { display:flex; align-items:center; justify-content:center; flex:none; min-width:176rpx; min-height:72rpx; padding:17rpx 32rpx; border-radius:999rpx; background:#da5415; color:#fff; font-size:23rpx; font-weight:650; text-align:center; }
.closed-hint { margin-bottom:18rpx; padding:18rpx 20rpx; color:#b5491c; font-size:19rpx; }
</style>
