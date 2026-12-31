<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useProductApi, type AllDishProduct } from '@/api/useProductApi'
import DishImage from '@/components/DishImage.vue'
import MiniShell from '@/components/MiniShell.vue'
import { useProductTypeStore } from '@/stores/productTypes'
import { useMenuStore } from '@/stores/menu'
import { formatMoney } from '@/common/order-utils'

const menuStore = useMenuStore()
const productApi = useProductApi()
const productTypeStore = useProductTypeStore()
const dishes = ref<AllDishProduct[]>([])
const selectedCategory = ref('全部')
const loading = ref(false)
const error = ref('')
let loadSequence = 0

const categories = computed(() => ['全部', ...new Set(dishes.value.map(dish => dish.category))])
const visibleDishes = computed(() => selectedCategory.value === '全部'
  ? dishes.value
  : dishes.value.filter(dish => dish.category === selectedCategory.value))

onShow(() => {
  void productTypeStore.load()
  void loadAllDishes()
})

async function loadAllDishes() {
  const sequence = ++loadSequence
  loading.value = true
  error.value = ''
  try {
    const result = await productApi.getAllDishes()
    if (sequence === loadSequence) {
      dishes.value = result
      menuStore.syncLikeStates(result)
      if (!categories.value.includes(selectedCategory.value))
        selectedCategory.value = '全部'
    }
  }
  catch (loadError) {
    if (sequence === loadSequence)
      error.value = loadError instanceof Error ? loadError.message : '菜品加载失败，请稍后重试。'
  }
  finally {
    if (sequence === loadSequence)
      loading.value = false
  }
}

async function toggleDishLike(productId: number) {
  try {
    await menuStore.toggleLike(productId)
  } catch (likeError) {
    uni.showToast({
      title: likeError instanceof Error ? likeError.message : '点赞状态更新失败，请重试。',
      icon: 'none',
    })
  }
}

</script>

<template>
  <MiniShell title="所有菜品" subtitle="浏览食堂已上架的全部菜品" back>
    <view class="dish-intro surface">
      <view class="dish-intro-icon"><u-icon name="grid" size="26" color="#9b592b" /></view>
      <view class="dish-intro-copy">
        <text class="dish-intro-title">全部上架菜品</text>
        <text class="dish-intro-note">{{ loading ? '正在加载菜品…' : `共 ${dishes.length} 道菜品` }} · 按分类浏览</text>
      </view>
    </view>

    <scroll-view v-if="categories.length > 1" class="category-scroll" scroll-x :show-scrollbar="false">
      <view class="category-list">
        <button
          v-for="category in categories"
          :key="category"
          class="category-chip"
          :class="{ selected: selectedCategory === category }"
          hover-class="category-chip-hover"
          @click="selectedCategory = category"
        >
          {{ category }}
        </button>
      </view>
    </scroll-view>

    <view class="dish-grid">
      <view v-for="dish in visibleDishes" :key="dish.id" class="dish-card surface">
        <DishImage class="dish-image" :image-url="dish.imageUrl" :category-image-url="productTypeStore.imageFor(dish.category)" :category="dish.category" />
        <view class="dish-body">
          <view class="dish-title-row">
            <text class="dish-name">{{ dish.name }}</text>
            <text class="dish-category">{{ dish.category }}</text>
          </view>
          <text v-if="dish.description" class="dish-description">{{ dish.description }}</text>
          <text v-if="dish.tag" class="dish-tag">{{ dish.tag }}</text>
          <view class="dish-meta"><text>¥{{ formatMoney(dish.price) }}</text><text>库存 {{ dish.stock }}</text></view>
          <view class="dish-footer">
            <text class="dish-sold">已售 {{ dish.sold }}</text>
            <button
              class="dish-like"
              :class="{ liked: menuStore.isLiked(dish.id), 'like-pending': menuStore.isLiking(dish.id) }"
              :disabled="menuStore.isLiking(dish.id)"
              :aria-pressed="menuStore.isLiked(dish.id)"
              :aria-label="`${menuStore.isLiked(dish.id) ? '取消' : '点赞'}${dish.name}，当前 ${menuStore.likeCount(dish.id)} 赞`"
              hover-class="dish-like-hover"
              @click="toggleDishLike(dish.id)"
            >
              <text class="like-heart">{{ menuStore.isLiked(dish.id) ? '♥' : '♡' }}</text>
              <text class="like-count">{{ menuStore.likeCount(dish.id) }}</text>
            </button>
          </view>
        </view>
      </view>
    </view>

    <view v-if="loading && !dishes.length" class="dish-state">正在加载所有菜品…</view>
    <view v-else-if="error" class="dish-state">
      <text>{{ error }}</text>
      <button class="retry-button" hover-class="retry-button-hover" @click="loadAllDishes">重新加载</button>
    </view>
    <view v-else-if="!visibleDishes.length" class="dish-state">{{ selectedCategory === '全部' ? '暂无已上架菜品。' : '当前分类暂无菜品。' }}</view>
  </MiniShell>
</template>

<style lang="scss" scoped>
.dish-intro { display:flex; align-items:center; gap:16rpx; margin-bottom:16rpx; padding:20rpx; border:1rpx solid #f0dfd0; background:#fffdf7; }.dish-intro-icon { display:flex; align-items:center; justify-content:center; width:64rpx; height:64rpx; flex:none; border-radius:20rpx; background:#fbe8cd; }.dish-intro-copy { display:flex; flex-direction:column; gap:4rpx; }.dish-intro-title { color:#39251e; font-size:23rpx; font-weight:700; }.dish-intro-note { color:#94877d; font-size:17rpx; }
.category-scroll { width:100%; margin-bottom:16rpx; white-space:nowrap; }.category-list { display:inline-flex; gap:10rpx; padding:2rpx 0; }.category-chip { flex:none; padding:12rpx 22rpx; border:1rpx solid #efdfd1; border-radius:999rpx; color:#826d5c; background:#fffdf7; font-size:18rpx; line-height:1.3; }.category-chip::after { border:0; }.category-chip.selected { border-color:#da5415; color:#fff; background:#da5415; }.category-chip-hover { opacity:.8; }
.dish-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:14rpx; }.dish-card { min-width:0; overflow:hidden; border:1rpx solid #f0e4d9; background:#fffdf7; }.dish-image { display:block; width:100%; aspect-ratio:1 / 1; background-color:#f7e9dc; }.dish-body { display:flex; flex-direction:column; gap:9rpx; padding:14rpx; }.dish-title-row { display:flex; align-items:center; justify-content:space-between; gap:6rpx; }.dish-name { overflow:hidden; color:#4c3628; font-size:21rpx; font-weight:650; text-overflow:ellipsis; white-space:nowrap; }.dish-category { flex:none; padding:4rpx 8rpx; border-radius:999rpx; color:#98633e; background:#fff1e4; font-size:15rpx; }.dish-description { color:#776359; font-size:16rpx; line-height:1.4; }.dish-tag { align-self:flex-start; padding:3rpx 9rpx; border-radius:999rpx; color:#b5491c; background:#fff1e4; font-size:15rpx; }.dish-meta { display:flex; align-items:center; justify-content:space-between; gap:6rpx; color:#a04c2b; font-size:19rpx; font-weight:650; }.dish-meta text + text { color:#928276; font-size:16rpx; font-weight:400; }.dish-footer { display:flex; align-items:center; justify-content:space-between; gap:4rpx; }.dish-sold { color:#a18d7b; font-size:15rpx; }.dish-like { display:flex; flex:none; align-items:center; justify-content:center; gap:4rpx; min-width:74rpx; min-height:48rpx; padding:0 8rpx; border-radius:14rpx; color:#9b7355; background:#f8eee5; line-height:1; }.dish-like::after { border:0; }.dish-like.liked { color:#ac5332; background:#fff0e3; }.like-heart { font-size:24rpx; }.like-count { font-size:17rpx; }
.dish-state { display:flex; flex-direction:column; align-items:center; gap:16rpx; padding:46rpx 20rpx; color:#716257; text-align:center; font-size:20rpx; }.retry-button { padding:12rpx 22rpx; border-radius:14rpx; color:#fff; background:#da5415; font-size:18rpx; line-height:1.4; }.retry-button::after { border:0; }.retry-button-hover { opacity:.8; }
.dish-like.like-pending { opacity:.62; }.dish-like-hover { opacity:.82; }
</style>
