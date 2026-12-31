<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { navigation } from '@/router'
import { authApi, loadCurrentAdmin, orderApi, type AdminIdentity } from '@/api'

const route = useRoute()
const router = useRouter()
const currentAdmin = ref<AdminIdentity | null>(null)
const pendingOrderCount = ref(0)
const pendingOrderBadge = computed(() => pendingOrderCount.value > 99 ? '99+' : String(pendingOrderCount.value))
const title = computed(() => String(route.meta.title || '运营总览'))
const crumb = computed(() => String(route.meta.crumb || '工作台 / 运营总览'))
const adminName = computed(() => currentAdmin.value?.displayName || currentAdmin.value?.username || '系统管理员')
const adminInitial = computed(() => [...adminName.value][0] || '管')
const currentDate = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())

let orderCountTimer: ReturnType<typeof setInterval> | null = null
async function refreshPendingOrderCount() {
  try {
    const result = await orderApi.list({ status: 'PENDING', page: 1, pageSize: 1 })
    pendingOrderCount.value = Math.max(0, result.meta.pendingCount)
  } catch {
    // Keep the last known count when the API is temporarily unavailable.
  }
}

onMounted(async () => {
  currentAdmin.value = await loadCurrentAdmin()
  void refreshPendingOrderCount()
  orderCountTimer = setInterval(() => { void refreshPendingOrderCount() }, 15000)
})

onBeforeUnmount(() => {
  if (orderCountTimer) clearInterval(orderCountTimer)
  orderCountTimer = null
})

async function signOut() {
  try {
    await authApi.logout()
  } catch {
    // The local session is cleared by authApi even if the server is unreachable.
  }
  await router.replace('/login')
}
</script>

<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <div class="brand"><div class="brand-mark">食</div><div><strong>园区食堂</strong><span>运营管理平台</span></div></div>
      <div class="side-caption">运营工作台</div>
      <el-menu :default-active="route.path" class="admin-menu" router>
        <el-menu-item v-for="item in navigation" :key="item.path" :index="item.path"><span class="nav-icon" aria-hidden="true">{{ item.icon }}</span><span>{{ item.label }}</span><span v-if="item.path === '/orders' && pendingOrderCount > 0" class="nav-count" role="status" aria-live="polite" aria-atomic="true" :aria-label="`${pendingOrderCount} 笔待备餐订单`">{{ pendingOrderBadge }}</span></el-menu-item>
      </el-menu>
      <div class="sidebar-bottom"><div class="sidebar-status"><span class="online-dot" /> 食堂服务正常</div><div class="admin-profile"><div class="admin-avatar">{{ adminInitial }}</div><div><strong>{{ adminName }}</strong><span>食堂管理员</span></div><el-button class="profile-more" text aria-label="退出登录" title="退出登录" @click="signOut">↪</el-button></div></div>
    </aside>
    <main class="main-area">
      <header class="topbar"><div><div class="breadcrumb">{{ crumb }}</div><h1>{{ title }}</h1></div><div class="top-actions"><div class="date-display"><span class="top-icon">▦</span> {{ currentDate }}</div><el-button class="icon-button" circle aria-label="搜索">⌕</el-button><el-button class="icon-button notification" circle aria-label="通知">♧<i /></el-button><div class="top-user"><div class="admin-avatar small">{{ adminInitial }}</div><span>{{ adminName }}</span><span class="chevron">⌄</span></div></div></header>
      <div class="page-content"><RouterView /></div>
      <footer class="app-footer"><span>园区食堂运营管理平台</span><span>© 2025 园区后勤服务中心</span></footer>
    </main>
  </div>
</template>
