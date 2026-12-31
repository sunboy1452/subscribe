<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { onHide, onShow } from '@dcloudio/uni-app'
import DishImage from '@/components/DishImage.vue'
import MiniShell from '@/components/MiniShell.vue'
import { useProductTypeStore } from '@/stores/productTypes'
import type { MealPeriod } from '@/api/useSystemConfigurationApi'
import { useMenuStore } from '@/stores/menu'
import { useOrderStore } from '@/stores/order'
import { useSystemConfigurationStore } from '@/stores/systemConfiguration'
import { isMealPeriodOpen, formatMoney } from '@/common/order-utils'

const store = useOrderStore()
const menuStore = useMenuStore()
const configurationStore = useSystemConfigurationStore()
const productTypeStore = useProductTypeStore()
const selected = ref('全部')
const ordersReady = ref(false)
const nowTimestamp = ref(Date.now())
let clockTimer: ReturnType<typeof setInterval> | null = null
const categories = computed(() => ['全部', ...new Set(menuStore.items.map(item => item.category))])
const mealOptions: { key: MealPeriod; label: string }[] = [
  { key: 'BREAKFAST', label: '早餐' },
  { key: 'LUNCH', label: '中餐' },
  { key: 'DINNER', label: '晚餐' },
  { key: 'LATE_NIGHT', label: '夜宵' },
]
const enabledMealOptions = computed(() => mealOptions.filter(meal => configurationStore.configuration.mealPeriods[meal.key]))
const selectedMeal = computed(() => enabledMealOptions.value.find(meal => meal.key === store.selectedMealPeriod) ?? enabledMealOptions.value[0])
const selectedMealRange = computed(() => selectedMeal.value ? configurationStore.configuration.mealPeriods[selectedMeal.value.key] : null)
function isMealOpen(period: MealPeriod) {
  const range = configurationStore.configuration.mealPeriods[period]
  if (!range) return false
  return isMealPeriodOpen(range, new Date(nowTimestamp.value))
}
const selectedMealOpen = computed(() => selectedMeal.value ? isMealOpen(selectedMeal.value.key) : false)
function mealClosedLabel(period: MealPeriod) {
  const range = configurationStore.configuration.mealPeriods[period]
  if (!range) return '未开放'
  const start = Number(range.startTime.slice(0, 2)) * 60 + Number(range.startTime.slice(3, 5))
  const end = Number(range.endTime.slice(0, 2)) * 60 + Number(range.endTime.slice(3, 5))
  const now = new Date(nowTimestamp.value)
  const current = now.getHours() * 60 + now.getMinutes()
  if (end <= start) return '非点餐时段'
  return current < start ? '未开始' : '已结束'
}
function formatTime(value: string | undefined) { return value?.slice(0, 5) ?? '' }
const visibleItems = computed(() => {
  return selected.value === '全部' ? menuStore.items : menuStore.items.filter(item => item.category === selected.value)
})
watch(categories, values => {
  if (!values.includes(selected.value)) selected.value = '全部'
})
function canOrder(item: { active?: boolean; stock: number }) {
  return ordersReady.value && !menuStore.loading && menuStore.published && menuStore.mealPeriod === store.selectedMealPeriod && configurationStore.configuration.onlineOrderingEnabled && selectedMealOpen.value && item.active !== false && item.stock > 0
}
function limitHint(id: number) {
  if (!ordersReady.value) return '正在读取本餐次限购情况…'
  const selectedQuantity = store.quantityFor(id)
  const purchasedToday = store.orderedQuantityFor(id)
  return `今日累计 ${purchasedToday + selectedQuantity}/${configurationStore.configuration.perUserProductLimit} 份 · 本单 ${selectedQuantity}/${configurationStore.configuration.perOrderProductLimit} 份`
}
function addDish(item: { id: number; active?: boolean; stock: number }) {
  nowTimestamp.value = Date.now()
  if (!ordersReady.value) {
    uni.showToast({ title: '正在读取限购信息，请稍候。', icon: 'none' })
    return
  }
  if (!configurationStore.configuration.onlineOrderingEnabled) {
    uni.showToast({ title: '在线点餐暂未开放。', icon: 'none' })
    return
  }
  if (!selectedMealOpen.value) {
    uni.showToast({ title: '当前不在点餐时段内，暂不可点餐。', icon: 'none' })
    return
  }
  if (item.active === false || item.stock <= 0) {
    uni.showToast({ title: '该菜品当前暂不可点。', icon: 'none' })
    return
  }
  const selectedQuantity = store.quantityFor(item.id)
  const purchasedToday = store.orderedQuantityFor(item.id)
  if (purchasedToday + selectedQuantity >= configurationStore.configuration.perUserProductLimit) {
    uni.showToast({ title: `已达当天限购上限（${configurationStore.configuration.perUserProductLimit}份）。`, icon: 'none' })
    return
  }
  if (selectedQuantity >= configurationStore.configuration.perOrderProductLimit) {
    uni.showToast({ title: `单笔每菜最多${configurationStore.configuration.perOrderProductLimit}份。`, icon: 'none' })
    return
  }
  if (selectedQuantity >= item.stock) {
    uni.showToast({ title: '该菜品库存不足。', icon: 'none' })
    return
  }
  store.addToCart(item.id)
}
function confirm() {
  nowTimestamp.value = Date.now()
  if (!selectedMealOpen.value) {
    uni.showToast({ title: '当前不在点餐时段内，暂不可下单。', icon: 'none' })
    return
  }
  if (!ordersReady.value || menuStore.loading || !menuStore.published || menuStore.mealPeriod !== store.selectedMealPeriod || !configurationStore.configuration.onlineOrderingEnabled || !store.cartCount || !enabledMealOptions.value.length) return
  uni.navigateTo({ url: '/pages/confirm/confirm' })
}
function selectMeal(period: MealPeriod) {
  store.setMealPeriod(period)
  ordersReady.value = false
  void menuStore.loadPublishedMenu(period).then(() => {
    if (menuStore.published) store.reconcileCart()
    ordersReady.value = true
  })
}
onShow(() => {
  ordersReady.value = false
  nowTimestamp.value = Date.now()
  if (clockTimer) clearInterval(clockTimer)
  clockTimer = setInterval(() => { nowTimestamp.value = Date.now() }, 15000)
  void productTypeStore.load()
  void configurationStore.load().then(() => {
    if (!configurationStore.configuration.onlineOrderingEnabled) return
    if (!enabledMealOptions.value.some(meal => meal.key === store.selectedMealPeriod))
      store.setMealPeriod(enabledMealOptions.value[0]?.key ?? 'LUNCH')
    void Promise.all([menuStore.loadPublishedMenu(store.selectedMealPeriod), store.fetchOrders()])
      .then(() => { if (menuStore.published) store.reconcileCart(); ordersReady.value = true })
      .catch(error => uni.showToast({ title: error instanceof Error ? error.message : '订单限购信息加载失败，请重试。', icon: 'none' }))
  })
})
onHide(() => {
  if (clockTimer) clearInterval(clockTimer)
  clockTimer = null
})
</script>

<template>
  <MiniShell title="今日点餐" subtitle="选择售卖餐次和菜品" active-tab="order" show-nav>
    <view class="service-banner"><text class="banner-mark">今日餐单</text><text class="banner-copy">{{ selectedMeal?.label ?? '当前未开放餐次' }}{{ selectedMealRange ? ` · ${formatTime(selectedMealRange.startTime)}—${formatTime(selectedMealRange.endTime)}` : '' }}</text><text class="banner-time">餐次时间按系统配置 · {{ menuStore.items.length }} 道菜品可选</text></view>
    <view class="limit-notice"><text class="limit-notice-icon">!</text><text>限购提醒：每人每种菜品当天累计最多 {{ configurationStore.configuration.perUserProductLimit }} 份（跨餐次）；每笔订单每种菜品最多 {{ configurationStore.configuration.perOrderProductLimit }} 份。</text></view>
    <view v-if="!configurationStore.loading && configurationStore.configuration.onlineOrderingEnabled && enabledMealOptions.length" class="meal-switch surface">
      <view v-for="meal in enabledMealOptions" :key="meal.key" class="meal-option" :class="{ active: selectedMeal?.key === meal.key }" @click="selectMeal(meal.key)">
        <view class="meal-heading"><text class="meal-label">{{ meal.label }}</text><text v-if="store.cartCountFor(meal.key)" class="meal-cart-badge">已选{{ store.cartCountFor(meal.key) }}份</text></view>
        <text class="meal-time" :class="{ ended: !isMealOpen(meal.key) }">{{ isMealOpen(meal.key) ? `${formatTime(configurationStore.configuration.mealPeriods[meal.key]?.startTime)}—${formatTime(configurationStore.configuration.mealPeriods[meal.key]?.endTime)}` : mealClosedLabel(meal.key) }}</text>
      </view>
    </view>
    <scroll-view v-if="!configurationStore.loading && configurationStore.configuration.onlineOrderingEnabled && enabledMealOptions.length" class="categories" scroll-x :enhanced="true" :show-scrollbar="false"><view class="category-track"><view v-for="category in categories" :key="category" class="category" :class="{ chosen: selected === category }" @click="selected = category"><text>{{ category }}</text><text class="category-count">{{ category === '全部' ? menuStore.items.length : menuStore.items.filter(item => item.category === category).length }}</text></view></view></scroll-view>
    <view v-if="!selectedMealOpen && menuStore.published && !menuStore.loading" class="ended-notice"><text class="ended-dot">!</text><text>当前不在点餐时段内，菜品可查看，暂不可加入购物车或提交订单。</text></view>
    <view v-if="configurationStore.loading || menuStore.loading" class="menu-state surface">正在加载今日菜单…</view>
    <view v-else-if="!configurationStore.configuration.onlineOrderingEnabled" class="menu-state surface">在线点餐暂未开放，请联系食堂服务台。</view>
    <view v-else-if="menuStore.error" class="menu-state surface">{{ menuStore.error }}</view>
    <view v-else-if="!enabledMealOptions.length" class="menu-state surface">当前没有已启用的售卖餐次，请联系管理员配置时间段。</view>
    <view v-else-if="!menuStore.published" class="menu-state surface">今日菜单尚未发布，稍后再来看看。</view>
    <view v-else-if="!visibleItems.length" class="menu-state surface">当前分类没有可供应菜品。</view>
    <view v-else class="menu-list">
      <view v-for="item in visibleItems" :key="item.id" class="food-card surface" :class="{ unavailable: !canOrder(item) }">
        <DishImage class="food-image" :image-url="item.imageUrl" :category-image-url="productTypeStore.imageFor(item.category)" :category="item.category" />
        <view class="food-info"><view class="food-title-row"><text class="food-name">{{ item.name }}</text><text class="food-stock">{{ item.active === false ? '已下架' : item.stock <= 0 ? '暂时售罄' : `余 ${item.stock} 份` }}</text></view><text class="food-desc">{{ item.description }}</text><text class="limit-hint">{{ limitHint(item.id) }}</text><text v-if="item.tag" class="food-tag">{{ item.tag }}</text><view class="food-bottom"><text class="price">¥{{ formatMoney(item.price) }}</text><view class="counter"><view v-if="store.quantityFor(item.id)" class="counter-button minus" role="button" aria-label="减少一份" @click="store.removeFromCart(item.id)">−</view><text v-if="store.quantityFor(item.id)" class="quantity">{{ store.quantityFor(item.id) }}</text><text v-if="!selectedMealOpen" class="dish-ended">{{ selectedMeal ? mealClosedLabel(selectedMeal.key) : '暂不可点' }}</text><view v-else class="counter-button plus" :class="{ maxed: store.quantityFor(item.id) >= store.maxQuantityFor(item.id), unavailable: !canOrder(item) }" :style="{ opacity: canOrder(item) && store.quantityFor(item.id) < store.maxQuantityFor(item.id) ? 1 : 0.45 }" role="button" :aria-disabled="!canOrder(item) || store.quantityFor(item.id) >= store.maxQuantityFor(item.id)" :aria-label="!canOrder(item) ? '当前不可点' : store.quantityFor(item.id) >= store.maxQuantityFor(item.id) ? '该菜品已达限购数量' : '添加一份'" @click="addDish(item)">{{ !canOrder(item) ? '×' : store.quantityFor(item.id) >= store.maxQuantityFor(item.id) ? '✓' : '+' }}</view></view></view></view>
      </view>
    </view>
    <template #footer><view v-if="!configurationStore.loading && !menuStore.loading && configurationStore.configuration.onlineOrderingEnabled" class="cart-bar"><view class="cart-summary"><text class="cart-icon">🛒<text v-if="store.cartCount" class="cart-badge">{{ store.cartCount }}</text></text><view><text class="cart-total">¥{{ formatMoney(store.cartTotal) }}</text><text class="cart-tip">{{ selectedMeal?.label }}已选 {{ store.cartCount }} 份</text></view></view><view class="checkout" :class="{ disabled: !ordersReady || menuStore.mealPeriod !== store.selectedMealPeriod || !store.cartCount || !enabledMealOptions.length || !selectedMealOpen }" :aria-disabled="!ordersReady || menuStore.mealPeriod !== store.selectedMealPeriod || !store.cartCount || !enabledMealOptions.length || !selectedMealOpen" @click="confirm">{{ !ordersReady ? '读取限购…' : !selectedMealOpen && selectedMeal ? mealClosedLabel(selectedMeal.key) : '去结算' }}</view></view></template>
  </MiniShell>
</template>

<style lang="scss" scoped>
.service-banner { display:flex; flex-direction:column; gap:7rpx; padding:22rpx 24rpx; border-radius:24rpx; background:linear-gradient(110deg,#fff2e4,#fff2e4); }.banner-mark { color:#b5491c; font-size:19rpx; font-weight:700; }.banner-copy { font-size:24rpx; font-weight:650; }.banner-time { color:#8b796d; font-size:18rpx; }.limit-notice { display:flex; align-items:flex-start; gap:10rpx; margin-top:14rpx; padding:14rpx 16rpx; border:1rpx solid #f0d7c7; border-radius:16rpx; background:#fff8f2; color:#7f4c35; font-size:18rpx; line-height:1.5; }.limit-notice-icon { display:flex; align-items:center; justify-content:center; width:28rpx; height:28rpx; flex:none; border-radius:50%; background:#f3e0d3; color:#da5415; font-weight:700; }.meal-switch { display:flex; gap:10rpx; margin-top:16rpx; padding:8rpx; }.meal-option { display:flex; flex:1; flex-direction:column; align-items:center; gap:5rpx; min-height:82rpx; justify-content:center; border-radius:18rpx; color:#776359; }.meal-option.active { background:#fff2e4; color:#c9420b; }.meal-label { font-size:21rpx; font-weight:650; }.meal-time { font-size:17rpx; color:#8b796d; }.meal-option.active .meal-time { color:#b5491c; }.categories { white-space:nowrap; margin:18rpx 0; }.category { display:inline-flex; padding:12rpx 23rpx; margin-right:10rpx; border-radius:999rpx; color:#776359; background:rgba(255,255,255,.75); font-size:21rpx; }.category.chosen { background:var(--canteen-primary); color:white; }.menu-list { display:flex; flex-direction:column; gap:16rpx; }.menu-state { padding:40rpx 24rpx; color:#6d5c50; text-align:center; font-size:20rpx; }.food-card { display:flex; gap:18rpx; padding:18rpx; }.food-image { width:142rpx; height:150rpx; flex:none; border-radius:24rpx; }.food-info { display:flex; flex:1; flex-direction:column; min-width:0; }.food-title-row { display:flex; align-items:center; justify-content:space-between; gap:6rpx; }.food-name { font-size:25rpx; font-weight:700; }.food-stock { color:#ad9d90; font-size:17rpx; }.food-desc { margin-top:6rpx; color:#776359; font-size:18rpx; }.limit-hint { margin-top:6rpx; color:#9a7968; font-size:16rpx; }.food-tag { align-self:flex-start; margin-top:8rpx; padding:3rpx 10rpx; border-radius:999rpx; background:#fff2e4; color:#b5491c; font-size:16rpx; }.food-bottom { display:flex; align-items:center; justify-content:space-between; margin-top:auto; padding-top:8rpx; }.price { color:#da5415; font-size:26rpx; font-weight:700; }.counter { display:flex; align-items:center; gap:12rpx; }.counter-button { display:flex; align-items:center; justify-content:center; width:52rpx; height:52rpx; flex:none; border-radius:50%; font-size:30rpx; line-height:1; }.minus { border:1rpx solid #ede5dd; color:#c9420b; }.plus { background:#da5415; color:#fff; }.plus.maxed { background:#fff2e4; color:#b5491c; }.quantity { font-size:20rpx; }.cart-bar { display:flex; align-items:center; justify-content:space-between; padding:16rpx 30rpx; background:#fff; box-shadow:0 -8rpx 24rpx rgba(91,58,39,.08); }.cart-summary { display:flex; align-items:center; gap:18rpx; }.cart-icon { position:relative; font-size:40rpx; }.cart-badge { position:absolute; top:-8rpx; right:-14rpx; padding:2rpx 9rpx; border-radius:20rpx; background:#da5415; color:#fff; font-size:15rpx; }.cart-total,.cart-tip { display:block; }.cart-total { color:#da5415; font-size:27rpx; font-weight:700; }.cart-tip { color:#988578; font-size:17rpx; }.checkout { flex:none; min-width:176rpx; padding:16rpx 32rpx; border-radius:999rpx; background:#da5415; color:#fff; font-size:23rpx; font-weight:650; text-align:center; }.checkout.disabled { opacity:.45; }
.categories { margin:14rpx 0 18rpx; padding:0 2rpx; }
.category-track { display:inline-flex; align-items:center; gap:12rpx; }
.category { display:inline-flex; flex:none; align-items:center; gap:8rpx; margin:0; padding:13rpx 20rpx; border:1rpx solid #f5eee7; border-radius:999rpx; background:#fff; color:#79695e; font-size:19rpx; }
.category.chosen { border-color:#da5415; background:#da5415; color:#fff; font-weight:650; }
.category-count { min-width:25rpx; padding:2rpx 7rpx; border-radius:999rpx; background:#f3eee9; color:#89776a; font-size:15rpx; text-align:center; }
.category.chosen .category-count { background:rgba(255,255,255,.2); color:#fff; }
.ended-notice { display:flex; align-items:center; gap:10rpx; margin:0 0 16rpx; padding:14rpx 16rpx; border:1rpx solid #f0d7c7; border-radius:16rpx; background:#fff8f2; color:#b5491c; font-size:18rpx; }
.ended-dot { display:flex; align-items:center; justify-content:center; width:28rpx; height:28rpx; flex:none; border-radius:50%; background:#f3e0d3; color:#da5415; font-size:17rpx; font-weight:700; }
.dish-ended { padding:9rpx 15rpx; border-radius:999rpx; background:#f5ece6; color:#967665; font-size:17rpx; font-weight:650; }
.meal-heading { display:flex; align-items:center; justify-content:center; gap:8rpx; }
.meal-cart-badge { padding:2rpx 8rpx; border-radius:999rpx; background:#fff; color:#9a5c3e; font-size:14rpx; font-weight:600; }
.meal-option.active .meal-cart-badge { background:#da5415; color:#fff; }
</style>
