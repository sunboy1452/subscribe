<script setup lang="ts">
import { computed, ref } from 'vue'
import MiniShell from '@/components/MiniShell.vue'
import { useFeedbackStore, type FeedbackCategory } from '@/stores/feedback'
import { useUserStore } from '@/stores/user'

const feedbackStore = useFeedbackStore()
const userStore = useUserStore()
const categories: FeedbackCategory[] = ['菜品建议', '服务体验', '环境卫生', '其他']
const category = ref<FeedbackCategory>('菜品建议')
const anonymous = ref(false)
const content = ref('')
const submitterName = computed(() => userStore.userName.trim() || '林同学')
const recentEntries = computed(() => feedbackStore.entries.slice(0, 5))

function submit() {
  if (!content.value.trim()) {
    uni.showToast({ title: '请先写下你的建议', icon: 'none' })
    return
  }

  feedbackStore.submitFeedback({
    category: category.value,
    content: content.value,
    anonymous: anonymous.value,
    submitter: submitterName.value,
  })
  content.value = ''
  uni.showToast({ title: '意见已提交', icon: 'success' })
}
</script>

<template>
  <MiniShell title="意见箱" subtitle="你的建议，帮助食堂做得更好" back>
    <view class="intro-card">
      <view class="intro-mark">✎</view>
      <view class="intro-copy">
        <text class="intro-title">欢迎告诉我们</text>
        <text class="intro-desc">菜品、服务或环境方面的想法都可以写在这里。</text>
      </view>
    </view>

    <view class="form-card surface">
      <text class="field-title">反馈类型</text>
      <view class="category-list">
        <text
          v-for="item in categories"
          :key="item"
          class="category-chip"
          :class="{ active: category === item }"
          @click="category = item"
        >{{ item }}</text>
      </view>

      <view class="field-heading">
        <text class="field-title">具体建议</text>
        <text class="character-count">{{ content.length }}/300</text>
      </view>
      <textarea
        v-model="content"
        class="feedback-input"
        :maxlength="300"
        placeholder="说说你遇到的问题，或者希望我们改进的地方……"
        :show-confirm-bar="false"
      />

      <text class="field-title identity-title">提交方式</text>
      <view class="identity-options">
        <view class="identity-option" :class="{ selected: !anonymous }" @click="anonymous = false">
          <view class="radio-mark"><view v-if="!anonymous" /></view>
          <view class="identity-copy">
            <text class="identity-name">实名反馈</text>
            <text class="identity-note">{{ submitterName }} · 方便后续联系</text>
          </view>
        </view>
        <view class="identity-option" :class="{ selected: anonymous }" @click="anonymous = true">
          <view class="radio-mark"><view v-if="anonymous" /></view>
          <view class="identity-copy">
            <text class="identity-name">匿名反馈</text>
            <text class="identity-note">提交时不记录姓名</text>
          </view>
        </view>
      </view>

      <view class="privacy-note">
        <text class="privacy-mark">i</text>
        <text>反馈仅用于改进食堂服务。匿名模式不会在本地记录你的姓名。</text>
      </view>
    </view>

    <view class="submit-button" @click="submit">提交意见</view>

    <view class="history-heading">
      <text>我的反馈</text>
      <text class="history-count">{{ feedbackStore.entries.length }} 条</text>
    </view>
    <view v-if="recentEntries.length" class="history-list">
      <view v-for="item in recentEntries" :key="item.id" class="history-card surface">
        <view class="history-top">
          <text class="history-category">{{ item.category }}</text>
          <text class="history-status">{{ item.status }}</text>
        </view>
        <text class="history-content">{{ item.content }}</text>
        <view class="history-foot">
          <text>{{ item.anonymous ? '匿名提交' : `实名 · ${item.submitter}` }}</text>
          <text>{{ item.createdAt }}</text>
        </view>
      </view>
    </view>
    <view v-else class="empty-history surface">
      <text class="empty-mark">✦</text>
      <text>还没有提交过意见</text>
    </view>
    <view class="local-note">演示版本会保存在当前设备，尚未连接后台。</view>
  </MiniShell>
</template>

<style lang="scss" scoped>
.intro-card { display:flex; align-items:center; gap:16rpx; padding:22rpx; margin-bottom:18rpx; border-radius:24rpx; background:linear-gradient(120deg,#fff2e4,#fff9f3); }
.intro-mark { display:flex; align-items:center; justify-content:center; width:58rpx; height:58rpx; flex:none; border-radius:20rpx; background:rgba(255,255,255,.72); color:#da5415; font-size:31rpx; }
.intro-copy { display:flex; flex:1; flex-direction:column; gap:6rpx; }
.intro-title { color:#39251e; font-size:24rpx; font-weight:700; }
.intro-desc { color:#806c5c; font-size:18rpx; line-height:1.5; }
.form-card { padding:22rpx; }
.field-title { color:#39251e; font-size:22rpx; font-weight:650; }
.category-list { display:flex; flex-wrap:wrap; gap:10rpx; margin:14rpx 0 22rpx; }
.category-chip { display:flex; align-items:center; justify-content:center; min-height:58rpx; padding:0 18rpx; border:1rpx solid #ede5dd; border-radius:999rpx; background:#fffdf7; color:#76665a; font-size:19rpx; }
.category-chip.active { border-color:#da5415; background:#fff2e4; color:#c9420b; font-weight:600; }
.field-heading { display:flex; align-items:center; justify-content:space-between; }
.character-count { color:#9b897b; font-size:17rpx; }
.feedback-input { width:100%; min-height:210rpx; padding:18rpx; margin-top:12rpx; border:1rpx solid #ede5dd; border-radius:18rpx; background:#fffdf7; color:#39251e; font-size:20rpx; line-height:1.6; }
.identity-title { display:block; margin-top:22rpx; }
.identity-options { display:flex; gap:12rpx; margin-top:13rpx; }
.identity-option { display:flex; flex:1; align-items:flex-start; gap:11rpx; min-height:104rpx; padding:15rpx 12rpx; border:1rpx solid #ede5dd; border-radius:18rpx; background:#fffdf7; }
.identity-option.selected { border-color:#da5415; background:#fff9f3; }
.radio-mark { display:flex; align-items:center; justify-content:center; width:28rpx; height:28rpx; flex:none; margin-top:2rpx; border:2rpx solid #c7b5a6; border-radius:50%; }
.selected .radio-mark { border-color:#da5415; }
.radio-mark view { width:14rpx; height:14rpx; border-radius:50%; background:#da5415; }
.identity-copy { display:flex; flex:1; flex-direction:column; gap:6rpx; min-width:0; }
.identity-name { color:#39251e; font-size:19rpx; font-weight:650; }
.identity-note { color:#776359; font-size:16rpx; line-height:1.45; }
.privacy-note { display:flex; align-items:flex-start; gap:9rpx; margin-top:18rpx; color:#817164; font-size:17rpx; line-height:1.5; }
.privacy-mark { display:flex; align-items:center; justify-content:center; width:26rpx; height:26rpx; flex:none; border-radius:50%; background:#fff2e4; color:#b5491c; font-size:16rpx; }
.submit-button { display:flex; align-items:center; justify-content:center; min-height:84rpx; margin-top:18rpx; border-radius:24rpx; background:#da5415; color:#fff; font-size:24rpx; font-weight:650; }
.history-heading { display:flex; align-items:center; justify-content:space-between; margin:28rpx 4rpx 13rpx; color:#39251e; font-size:24rpx; font-weight:700; }
.history-count { color:#b5491c; font-size:18rpx; font-weight:400; }
.history-list { display:flex; flex-direction:column; gap:12rpx; }
.history-card { padding:19rpx; }
.history-top,.history-foot { display:flex; align-items:center; justify-content:space-between; gap:10rpx; }
.history-category { color:#b5491c; font-size:19rpx; font-weight:650; }
.history-status { padding:5rpx 12rpx; border-radius:999rpx; background:#fff2e4; color:#b5491c; font-size:16rpx; }
.history-content { display:block; margin-top:12rpx; color:#39251e; font-size:20rpx; line-height:1.55; overflow-wrap:anywhere; }
.history-foot { margin-top:13rpx; color:#938173; font-size:16rpx; }
.empty-history { display:flex; flex-direction:column; align-items:center; gap:9rpx; padding:35rpx; color:#776359; font-size:19rpx; }
.empty-mark { color:#da5415; font-size:34rpx; }
.local-note { padding:17rpx 10rpx 8rpx; color:#938173; text-align:center; font-size:16rpx; }
</style>
