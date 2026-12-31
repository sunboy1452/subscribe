<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { reservationApi, type ReservationRecord, type ReservationStatus } from '@/api'

const filter = ref('全部预约')
const search = ref('')
const serviceFilter = ref('全部服务类型')
const dateFilter = ref('')
const page = ref(1)
const pageSize = 10
const records = ref<ReservationRecord[]>([])
const loading = ref(false)
const savingId = ref('')
const errorMessage = ref('')
const meta = reactive({
  total: 0,
  totalPages: 0,
  todayCount: 0,
  pendingCount: 0,
  completedCount: 0,
  cancelledCount: 0,
  haircutCount: 0,
  carWashCount: 0,
  serviceTypes: [] as string[],
})
const serviceTypes = computed(() => meta.serviceTypes.length ? meta.serviceTypes : ['理发预约', '洗车预约'])
const statusForFilter: Record<string, ReservationStatus | undefined> = {
  '全部预约': undefined,
  '待服务': 'PENDING',
  '已完成': 'COMPLETED',
  '已取消': 'CANCELLED',
}
let requestSequence = 0
let searchTimer: ReturnType<typeof setTimeout> | undefined

const filters = ['全部预约', '待服务', '已完成', '已取消']
const rows = computed(() => records.value)

async function loadReservations() {
  const requestId = ++requestSequence
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await reservationApi.list({
      keyword: search.value.trim() || undefined,
      status: statusForFilter[filter.value],
      service: serviceFilter.value === '全部服务类型' ? undefined : serviceFilter.value,
      date: dateFilter.value || undefined,
      page: page.value,
      pageSize,
    })
    if (requestId !== requestSequence) return
    records.value = result.data
    Object.assign(meta, result.meta)
  }
  catch (error) {
    if (requestId === requestSequence)
      errorMessage.value = error instanceof Error ? error.message : '预约记录加载失败。'
  }
  finally {
    if (requestId === requestSequence)
      loading.value = false
  }
}

function countFor(value: string) {
  if (value === '全部预约') return meta.total
  if (value === '待服务') return meta.pendingCount
  if (value === '已完成') return meta.completedCount
  return meta.cancelledCount
}

function statusLabel(status: ReservationStatus) {
  if (status === 'PENDING') return '待服务'
  if (status === 'COMPLETED') return '已完成'
  return '已取消'
}

function statusTag(status: ReservationStatus): 'warning' | 'success' | 'info' {
  return status === 'PENDING' ? 'warning' : status === 'COMPLETED' ? 'success' : 'info'
}

async function updateStatus(row: ReservationRecord, status: Exclude<ReservationStatus, 'PENDING'>) {
  if (savingId.value) return
  savingId.value = row.id
  try {
    await reservationApi.updateStatus(row.id, status)
    ElMessage.success(status === 'COMPLETED' ? '已完成服务。' : '预约已取消。')
    await loadReservations()
    const lastPage = Math.max(1, meta.totalPages)
    if (page.value > lastPage) {
      page.value = lastPage
      await loadReservations()
    }
  }
  catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '预约状态更新失败。')
  }
  finally {
    savingId.value = ''
  }
}

function changePage(nextPage: number) {
  page.value = nextPage
  void loadReservations()
}

watch([filter, serviceFilter, dateFilter], () => {
  page.value = 1
  void loadReservations()
})
watch(search, () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    page.value = 1
    void loadReservations()
  }, 250)
})
onMounted(() => { void loadReservations() })
onUnmounted(() => { if (searchTimer) clearTimeout(searchTimer) })
</script>

<template>
  <div>
    <div class="page-heading"><div><h2>预约管理</h2><p>管理园区理发、洗车等员工服务预约时段。</p></div><el-button type="primary" @click="$router.push('/settings')">⚙　预约设置</el-button></div>
    <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" class="reservation-alert" />
    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-top">今日预约<span class="kpi-icon">◷</span></div><div class="kpi-value">{{ meta.todayCount }}</div><div class="kpi-bottom">各类服务合计</div></div>
      <div class="kpi-card"><div class="kpi-top">待服务<span class="kpi-icon" style="background:#fff3e7;color:#bc8249">!</span></div><div class="kpi-value">{{ meta.pendingCount }}</div><div class="kpi-bottom">请及时确认服务状态</div></div>
      <div class="kpi-card"><div class="kpi-top">理发预约<span class="kpi-icon">✂</span></div><div class="kpi-value">{{ meta.haircutCount }}</div><div class="kpi-bottom">全部预约记录</div></div>
      <div class="kpi-card"><div class="kpi-top">洗车预约<span class="kpi-icon" style="background:#edf4f8;color:#6e91a4">◉</span></div><div class="kpi-value">{{ meta.carWashCount }}</div><div class="kpi-bottom">全部预约记录</div></div>
    </div>
    <section v-loading="loading" class="panel">
      <div class="reservation-filters"><el-radio-group v-model="filter"><el-radio-button v-for="item in filters" :key="item" :value="item">{{ item }} <span class="filter-count">{{ countFor(item) }}</span></el-radio-button></el-radio-group></div>
      <div class="toolbar"><el-input v-model="search" clearable class="search-field" placeholder="搜索预约编号、员工姓名" /><el-select v-model="serviceFilter" style="width: 170px"><el-option label="全部服务类型" value="全部服务类型" /><el-option v-for="service in serviceTypes" :key="service" :label="service" :value="service" /></el-select><el-date-picker v-model="dateFilter" type="date" value-format="YYYY-MM-DD" placeholder="选择预约日期" style="width: 170px" /><span class="toolbar-spacer" /><el-button plain @click="search = ''; filter = '全部预约'; serviceFilter = '全部服务类型'; dateFilter = ''">重置</el-button></div>
      <el-table :data="rows" empty-text="暂无预约记录" style="width: 100%">
        <el-table-column prop="id" label="预约编号" min-width="155" />
        <el-table-column label="员工信息" min-width="145"><template #default="{ row }"><span class="row-primary">{{ row.employee }}</span><span class="row-secondary">{{ row.department || '未填写部门' }}</span></template></el-table-column>
        <el-table-column prop="service" label="服务类型" min-width="130" />
        <el-table-column prop="date" label="预约日期" min-width="130" />
        <el-table-column prop="time" label="预约时段" min-width="130" />
        <el-table-column label="状态" width="120"><template #default="{ row }"><el-tag :type="statusTag(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right"><template #default="{ row }"><template v-if="row.status === 'PENDING'"><el-button link type="primary" :loading="savingId === row.id" @click="updateStatus(row, 'COMPLETED')">完成服务</el-button><el-button link type="danger" :disabled="savingId !== ''" @click="updateStatus(row, 'CANCELLED')">取消</el-button></template><span v-else class="muted-text">—</span></template></el-table-column>
      </el-table>
      <div class="pagination"><span>共 {{ meta.total }} 条预约</span><el-pagination background layout="prev, pager, next" :current-page="page" :page-size="pageSize" :total="meta.total" @current-change="changePage" /></div>
    </section>
  </div>
</template>

<style scoped>.reservation-alert{margin-bottom:14px}.reservation-filters{margin-bottom:16px}.filter-count{margin-left:5px;color:var(--el-text-color-secondary);font-size:12px}.muted-text{color:#9b8c82;font-size:13px}</style>
