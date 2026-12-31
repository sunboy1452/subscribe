<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { apiBaseUrl } from '@/common/http.interceptor'

const props = defineProps<{
  imageUrl?: string | null
  categoryImageUrl?: string | null
  category: string
}>()

const failedUrl = ref<string | null>(null)
function resolveImageUrl(value?: string | null) {
  if (!value) return null
  if (/^https?:\/\//i.test(value)) {
    const backendImagePath = value.match(/^https?:\/\/[^/]+(\/api\/products\/images\/.*)$/i)?.[1]
    if (backendImagePath) return `${apiBaseUrl}${backendImagePath}`
    const loopbackOrigin = value.match(/^https?:\/\/(?:localhost|127\.0\.0\.1|\[::1\])(?::\d+)?/i)?.[0]
    return loopbackOrigin ? `${apiBaseUrl}${value.slice(loopbackOrigin.length)}` : value
  }
  return `${apiBaseUrl}/${value.replace(/^\/+/, '')}`
}

const currentImageUrl = computed(() => {
  const dishImageUrl = resolveImageUrl(props.imageUrl)
  const categoryImageUrl = resolveImageUrl(props.categoryImageUrl)
  if (dishImageUrl && dishImageUrl !== failedUrl.value) return dishImageUrl
  if (categoryImageUrl && categoryImageUrl !== failedUrl.value) return categoryImageUrl
  return null
})

watch(() => [props.imageUrl, props.categoryImageUrl], () => { failedUrl.value = null })

function handleImageError() {
  failedUrl.value = currentImageUrl.value
}
</script>

<template>
  <view class="dish-image-root">
    <image
      v-if="currentImageUrl"
      class="dish-image-source"
      :src="currentImageUrl"
      mode="aspectFill"
      @error="handleImageError"
    />
    <view v-else class="dish-image-placeholder"><text>暂无图片</text></view>
  </view>
</template>

<style scoped>
.dish-image-root{position:relative;display:block;width:100%;height:100%;overflow:hidden;background:#fff2e4}
.dish-image-source,.dish-image-placeholder{position:absolute;top:0;right:0;bottom:0;left:0;width:100%;height:100%}
.dish-image-placeholder{display:flex;align-items:center;justify-content:center}
.dish-image-placeholder text{color:#988578;font-size:20rpx}
</style>
