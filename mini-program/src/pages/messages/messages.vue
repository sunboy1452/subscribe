<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import MiniShell from '@/components/MiniShell.vue'
import { initialMessages } from '@/data/demo'

const messages = ref(initialMessages.map(item => ({ ...item })))
const filter = ref('全部')
const filters = ['全部', '点餐提醒', '预约提醒', '公告']
const visible = computed(() => filter.value === '全部' ? messages.value : messages.value.filter(message => message.type === filter.value))
onLoad((options) => { if (options?.filter === 'announcement') filter.value = '公告' })
function markRead(id: number) { const message = messages.value.find(item => item.id === id); if (message) message.unread = false }
function readAll() { messages.value.forEach(message => message.unread = false) }
</script>

<template>
  <MiniShell title="消息通知" subtitle="订单与食堂公告都在这里" back>
    <view class="toolbar"><text class="unread">{{ messages.filter(item => item.unread).length }} 条未读消息</text><text class="read-all" @click="readAll">全部已读</text></view>
    <scroll-view class="filters" scroll-x :enhanced="true" :show-scrollbar="false"><text v-for="item in filters" :key="item" class="filter" :class="{ active: filter === item }" @click="filter = item">{{ item }}</text></scroll-view>
    <view class="message-list"><view v-for="message in visible" :key="message.id" class="message surface" @click="markRead(message.id)"><view class="message-icon" :class="{ announcement: message.type === '公告' }">{{ message.type === '公告' ? '◈' : '✓' }}</view><view class="message-body"><view class="message-title-row"><text class="message-title">{{ message.title }}</text><text v-if="message.unread" class="unread-dot" /></view><text class="message-content">{{ message.content }}</text><view class="message-foot"><text class="type">{{ message.type }}</text><text>{{ message.date }}</text></view></view></view></view>
    <view v-if="!visible.length" class="empty surface">暂无消息</view>
  </MiniShell>
</template>

<style lang="scss" scoped>
.toolbar { display:flex; align-items:center; justify-content:space-between; margin-bottom:16rpx; }.unread,.read-all { color:#b5491c; font-size:19rpx; }.read-all { color:var(--canteen-primary); }.filters { white-space:nowrap; margin-bottom:18rpx; }.filter { display:inline-block; margin-right:10rpx; padding:11rpx 17rpx; border-radius:999rpx; background:#fff; color:#788b80; font-size:18rpx; }.filter.active { background:var(--canteen-primary); color:#fff; }.message-list { display:flex; flex-direction:column; gap:14rpx; }.message { display:flex; gap:15rpx; padding:20rpx; }.message-icon { display:flex; align-items:center; justify-content:center; width:48rpx; height:48rpx; flex:none; border-radius:16rpx; background:#fff2e4; color:#b5491c; font-size:25rpx; }.message-icon.announcement { background:#fff2e4; color:#da5415; }.message-body { flex:1; }.message-title-row,.message-foot { display:flex; align-items:center; justify-content:space-between; }.message-title { font-size:22rpx; font-weight:650; }.unread-dot { width:12rpx; height:12rpx; border-radius:50%; background:#da5415; }.message-content { display:block; margin-top:8rpx; color:#776359; font-size:19rpx; line-height:1.55; }.message-foot { margin-top:12rpx; color:#a18e80; font-size:16rpx; }.type { color:#8a644b; }.empty { padding:48rpx; color:#776359; text-align:center; }
</style>
