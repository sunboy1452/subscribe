<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { orderApi, type OrderCancellationSource, type OrderPage, type OrderRecord, type OrderStatus } from '@/api'

const search = ref('')
const status = ref<OrderStatus | ''>('')
const date = ref(new Date().toLocaleDateString('sv-SE'))
const page = ref(1)
const pageSize = 20
const rows = ref<OrderRecord[]>([])
const loading = ref(false)
const errorMessage = ref('')
const cancellationDialogVisible = ref(false)
const cancellationTarget = ref<OrderRecord | null>(null)
const cancellationNote = ref('')
const cancelling = ref(false)
const canSubmitCancellation = computed(() => cancellationNote.value.trim().length > 0 && !cancelling.value)
const meta = ref<OrderPage['meta']>({ page: 1, pageSize, total: 0, totalPages: 0, todayCount: 0, pendingCount: 0, preparingCount: 0, readyCount: 0, todayRevenue: 0 })

const statuses: { label: string; value: OrderStatus | '' }[] = [
  { label: '全部状态', value: '' },
  { label: '待备餐', value: 'PENDING' },
  { label: '备餐中', value: 'PREPARING' },
  { label: '已备好', value: 'READY' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' },
]

let loadSequence = 0
let silentRefreshRunning = false
async function loadOrders(silent = false) {
  if (silent && (loading.value || silentRefreshRunning)) return
  if (silent) silentRefreshRunning = true
  const sequence = ++loadSequence
  if (!silent) {
    loading.value = true
    errorMessage.value = ''
  }
  try {
    const result = await orderApi.list({
      keyword: search.value.trim() || undefined,
      status: status.value || undefined,
      date: date.value || undefined,
      page: page.value,
      pageSize,
    })
    if (sequence !== loadSequence) return
    rows.value = result.data
    meta.value = result.meta
  } catch (error) {
    if (sequence === loadSequence && !silent) errorMessage.value = error instanceof Error ? error.message : '订单加载失败。'
  } finally {
    if (silent) silentRefreshRunning = false
    if (sequence === loadSequence && !silent) loading.value = false
  }
}

let refreshTimer: ReturnType<typeof setInterval> | null = null
onMounted(() => {
  void loadOrders()
  refreshTimer = setInterval(() => {
    if (!loading.value && document.visibilityState === 'visible') void loadOrders(true)
  }, 15000)
})
onBeforeUnmount(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  refreshTimer = null
})
watch([search, status, date], () => {
  if (page.value !== 1) page.value = 1
  else void loadOrders()
})
watch(page, () => { void loadOrders() })

function nextStatus(order: OrderRecord): OrderStatus | null {
  if (order.status === 'PENDING') return 'PREPARING'
  if (order.status === 'PREPARING') return 'READY'
  if (order.status === 'READY') return 'COMPLETED'
  return null
}

function canCancelByAdmin(order: OrderRecord) {
  return ['PENDING', 'PREPARING', 'READY'].includes(order.status)
}

function statusLabel(value: OrderStatus) {
  return statuses.find(item => item.value === value)?.label ?? value
}

function cancellationSummary(source: OrderCancellationSource | null, note: string | null) {
  const label = source === 'MERCHANT' ? '商户取消' : source === 'USER' ? '用户取消' : source === 'SYSTEM' ? '系统取消' : '取消来源未记录'
  const normalizedNote = note?.trim()
  return normalizedNote ? `${label}：${normalizedNote}` : label
}

function tagType(value: OrderStatus): 'success' | 'warning' | 'primary' | 'info' {
  return value === 'COMPLETED' || value === 'READY' ? 'success' : value === 'PENDING' ? 'warning' : value === 'PREPARING' ? 'primary' : 'info'
}

function orderItemsLabel(items: OrderRecord['items']) {
  return items.map(item => `${item.name} ×${item.quantity}`).join('、')
}

function orderQuantity(items: OrderRecord['items']) {
  return items.reduce((count, item) => count + item.quantity, 0)
}

async function advance(order: OrderRecord) {
  const next = nextStatus(order)
  if (!next) return
  try {
    await orderApi.updateStatus(order.id, next)
    ElMessage.success(`订单已更新为${statusLabel(next)}。`)
    await loadOrders()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '订单状态更新失败。')
  }
}

function openCancellationDialog(order: OrderRecord) {
  cancellationTarget.value = order
  cancellationNote.value = ''
  cancellationDialogVisible.value = true
}

async function cancelOrderByAdmin() {
  const order = cancellationTarget.value
  const note = cancellationNote.value.trim()
  if (!order || !note || cancelling.value) return
  cancelling.value = true
  try {
    await orderApi.cancelByAdmin(order.id, note)
    ElMessage.success('订单已取消，取消备注已保存。')
    cancellationDialogVisible.value = false
    cancellationTarget.value = null
    cancellationNote.value = ''
    await loadOrders()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '取消订单失败。')
  } finally {
    cancelling.value = false
  }
}

function exportOrders() { window.print() }
function resetFilters() {
  search.value = ''
  status.value = ''
  date.value = ''
}
</script>

<template>
  <div>
    <div class="page-heading"><div><h2>预点订单</h2><p>查看并处理用户订单，跟进备餐与取餐状态。</p></div><el-button @click="exportOrders">⇩　打印订单</el-button></div>
    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-top">今日订单<span class="kpi-icon">▤</span></div><div class="kpi-value">{{ meta.todayCount }}</div><div class="kpi-bottom">当天已提交</div></div>
      <div class="kpi-card"><div class="kpi-top">待备餐<span class="kpi-icon" style="background:#fff3e7;color:#bc8249">◷</span></div><div class="kpi-value">{{ meta.pendingCount }}</div><div class="kpi-bottom">需开始备餐</div></div>
      <div class="kpi-card"><div class="kpi-top">备餐中<span class="kpi-icon" style="background:#edf4f8;color:#6e91a4">◌</span></div><div class="kpi-value">{{ meta.preparingCount }}</div><div class="kpi-bottom">正在制作</div></div>
      <div class="kpi-card"><div class="kpi-top">今日预估营收<span class="kpi-icon">￥</span></div><div class="kpi-value">¥{{ Number(meta.todayRevenue).toFixed(2) }}</div><div class="kpi-bottom">已提交未取消订单</div></div>
    </div>
    <section class="panel">
      <div class="toolbar"><el-input v-model="search" clearable class="search-field" placeholder="搜索订单号或用户" /><el-select v-model="status" style="width: 150px"><el-option v-for="item in statuses" :key="item.label" :label="item.label" :value="item.value" /></el-select><el-date-picker v-model="date" type="date" clearable value-format="YYYY-MM-DD" style="width: 160px" /><span class="toolbar-spacer" /><el-button plain @click="resetFilters">重置筛选</el-button><el-button plain :loading="loading" @click="loadOrders">刷新</el-button></div>
      <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" class="orders-error" />
      <el-table :data="rows" v-loading="loading" empty-text="没有找到符合条件的订单" style="width: 100%">
        <el-table-column prop="id" label="订单编号" min-width="170"><template #default="{ row }"><span class="row-primary">{{ row.id }}</span></template></el-table-column>
        <el-table-column label="用户信息" min-width="140"><template #default="{ row }"><span class="row-primary">{{ row.employee }}</span></template></el-table-column>
        <el-table-column label="订购菜品" min-width="190"><template #default="{ row }"><span>{{ orderItemsLabel(row.items) }}</span><span v-if="row.note" class="row-secondary">用户备注：{{ row.note }}</span><span v-if="row.status === 'CANCELLED' && row.cancellationNote?.trim()" class="row-secondary cancellation-note">{{ cancellationSummary(row.cancellationSource, row.cancellationNote) }}</span></template></el-table-column>
        <el-table-column label="份数 / 金额" min-width="120"><template #default="{ row }">{{ orderQuantity(row.items) }} 份<span class="row-secondary">¥{{ Number(row.total).toFixed(2) }}</span></template></el-table-column>
        <el-table-column label="取餐时间" min-width="130"><template #default="{ row }">{{ row.pickupTime }}<span class="row-secondary">{{ row.date }} · {{ row.mealPeriod }}</span></template></el-table-column>
        <el-table-column label="下单时间" min-width="170"><template #default="{ row }">{{ new Date(row.createdAt).toLocaleString() }}</template></el-table-column>
        <el-table-column label="订单状态" width="115"><template #default="{ row }"><el-tag :type="tagType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
        <el-table-column label="操作" min-width="180" fixed="right"><template #default="{ row }"><div class="order-actions"><el-button v-if="nextStatus(row)" link type="primary" @click="advance(row)">{{ row.status === 'PENDING' ? '开始备餐' : row.status === 'PREPARING' ? '标记备好' : '确认取餐' }}</el-button><el-button v-if="canCancelByAdmin(row)" link type="danger" @click="openCancellationDialog(row)">取消订单</el-button><span v-if="!nextStatus(row) && !canCancelByAdmin(row)" class="muted-text">—</span></div></template></el-table-column>
      </el-table>
      <div class="pagination"><span>共 {{ meta.total }} 条</span><el-pagination background layout="prev, pager, next" :current-page="page" :page-size="pageSize" :total="meta.total" @current-change="page = $event" /></div>
    </section>
    <el-dialog v-model="cancellationDialogVisible" title="后台取消订单" width="480px" :close-on-click-modal="!cancelling">
      <p class="cancel-description">后台取消不受小程序取消时限限制。请填写取消原因；已完成订单不能取消。</p>
      <el-input v-model="cancellationNote" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请填写取消原因（必填）" />
      <template #footer><el-button :disabled="cancelling" @click="cancellationDialogVisible = false">返回</el-button><el-button type="danger" :loading="cancelling" :disabled="!canSubmitCancellation" @click="cancelOrderByAdmin">确认取消</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>.muted-text{color:#9b8c82;font-size:13px}.page-heading{margin-bottom:18px}.orders-error{margin-bottom:12px}.row-secondary{display:block}.cancellation-note{color:#da5415}.order-actions{display:flex;align-items:center;gap:4px}.cancel-description{margin:0 0 14px;color:#7d6a5e;font-size:13px;line-height:1.6}</style>
