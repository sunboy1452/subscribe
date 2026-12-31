<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { operationLogApi, type OperationLog } from '@/api'

const keyword = ref('')
const methodFilter = ref('')
const resultFilter = ref<'all' | 'success' | 'failed'>('all')
const page = ref(1)
const pageSize = 20
const loading = ref(false)
const errorMessage = ref('')
const rows = ref<OperationLog[]>([])
const meta = reactive({ page: 1, pageSize, total: 0, totalPages: 0, totalCalls: 0, success: 0, failed: 0 })
const pageCount = computed(() => Math.max(1, meta.totalPages))
let loadSequence = 0

async function loadLogs() {
  const sequence = ++loadSequence
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await operationLogApi.list({
      keyword: keyword.value.trim() || undefined,
      method: methodFilter.value || undefined,
      success: resultFilter.value === 'all' ? undefined : resultFilter.value === 'success',
      page: page.value,
      pageSize,
    })
    if (sequence !== loadSequence) return
    rows.value = result.data
    Object.assign(meta, result.meta)
  } catch (error) {
    if (sequence === loadSequence) errorMessage.value = error instanceof Error ? error.message : '操作日志加载失败。'
  } finally {
    if (sequence === loadSequence) loading.value = false
  }
}

watch([keyword, methodFilter, resultFilter], () => {
  page.value = 1
  void loadLogs()
})

onMounted(() => { void loadLogs() })

function changePage(nextPage: number) {
  if (nextPage < 1 || nextPage > pageCount.value || nextPage === page.value) return
  page.value = nextPage
  void loadLogs()
}

function formatTimestamp(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false,
  }).format(date)
}

function successful(statusCode: number) {
  return statusCode >= 200 && statusCode < 400
}

function methodType(method: string): 'primary' | 'success' | 'warning' | 'danger' | 'info' {
  if (method === 'POST') return 'success'
  if (method === 'PUT' || method === 'PATCH') return 'warning'
  if (method === 'DELETE') return 'danger'
  return method === 'GET' ? 'primary' : 'info'
}

function userTypeTag(userType: string | null): 'info' | 'warning' | 'success' | 'primary' {
  if (userType === '系统用户') return 'warning'
  if (userType === '订餐商户') return 'success'
  if (userType === '预约商户') return 'primary'
  return 'info'
}
</script>

<template>
  <div>
    <div class="page-heading">
      <div><h2>操作日志</h2><p>查看后台、小程序及公开接口的调用记录。</p></div>
      <el-button :loading="loading" @click="loadLogs">↻　刷新</el-button>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-top">接口调用总数<span class="kpi-icon">▤</span></div><div class="kpi-value">{{ meta.totalCalls }}</div><div class="kpi-bottom">已记录的 API 请求</div></div>
      <div class="kpi-card"><div class="kpi-top">成功调用<span class="kpi-icon">✓</span></div><div class="kpi-value">{{ meta.success }}</div><div class="kpi-bottom">HTTP 200–399</div></div>
      <div class="kpi-card"><div class="kpi-top">异常调用<span class="kpi-icon" style="background:#f8ece8;color:#da5415">!</span></div><div class="kpi-value">{{ meta.failed }}</div><div class="kpi-bottom">HTTP 400 及以上</div></div>
      <div class="kpi-card"><div class="kpi-top">当前筛选结果<span class="kpi-icon" style="background:#edf4f8;color:#6e91a4">⌕</span></div><div class="kpi-value">{{ meta.total }}</div><div class="kpi-bottom">符合条件的调用记录</div></div>
    </div>

    <section class="panel">
      <div class="toolbar">
        <el-input v-model="keyword" clearable class="search-field" placeholder="搜索接口路径、操作者或 IP 地址" />
        <el-select v-model="methodFilter" clearable placeholder="全部请求方式" style="width: 155px">
          <el-option v-for="method in ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS']" :key="method" :label="method" :value="method" />
        </el-select>
        <el-select v-model="resultFilter" style="width: 145px" aria-label="调用结果筛选">
          <el-option label="全部结果" value="all" />
          <el-option label="调用成功" value="success" />
          <el-option label="调用异常" value="failed" />
        </el-select>
        <span class="toolbar-spacer" />
        <el-button plain @click="keyword = ''; methodFilter = ''; resultFilter = 'all'">重置</el-button>
      </div>
      <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" class="log-error" />
      <el-table :data="rows" v-loading="loading" empty-text="暂无接口调用记录" style="width: 100%">
        <el-table-column label="调用时间" min-width="175"><template #default="{ row }">{{ formatTimestamp(row.createdAt) }}</template></el-table-column>
        <el-table-column label="接口" min-width="280"><template #default="{ row }"><div class="endpoint-cell"><el-tag size="small" :type="methodType(row.method)">{{ row.method }}</el-tag><code>{{ row.path }}</code></div></template></el-table-column>
        <el-table-column label="操作者" min-width="135"><template #default="{ row }">{{ row.actorName || '匿名调用' }}</template></el-table-column>
        <el-table-column label="用户类型" min-width="125"><template #default="{ row }"><el-tag size="small" :type="userTypeTag(row.userType)">{{ row.userType || '未登录' }}</el-tag></template></el-table-column>
        <el-table-column label="请求信息" min-width="135"><template #default="{ row }"><el-popover placement="left" trigger="click" width="520" :disabled="!row.requestInfo || row.requestInfo === '无参数'"><pre class="request-detail">{{ row.requestInfo || '无参数' }}</pre><template #reference><el-button link type="primary" :disabled="!row.requestInfo || row.requestInfo === '无参数'">{{ row.requestInfo && row.requestInfo !== '无参数' ? '查看详情' : '无参数' }}</el-button></template></el-popover></template></el-table-column>
        <el-table-column label="结果" width="130"><template #default="{ row }"><el-tag :type="successful(row.statusCode) ? 'success' : 'danger'">{{ row.statusCode }} · {{ successful(row.statusCode) ? '成功' : '异常' }}</el-tag></template></el-table-column>
        <el-table-column prop="durationMs" label="耗时" width="100" align="right"><template #default="{ row }">{{ row.durationMs }} ms</template></el-table-column>
        <el-table-column prop="ipAddress" label="来源 IP" min-width="145" />
      </el-table>
      <div class="pagination"><span>共 {{ meta.total }} 条记录</span><el-pagination background layout="prev, pager, next" :current-page="page" :page-size="pageSize" :total="meta.total" @current-change="changePage" /></div>
      <div class="log-note"><span>i</span><p>请求信息可查看查询参数和 JSON 请求体；密码、Token、验证码、手机号、邮箱等敏感字段会自动脱敏。</p></div>
    </section>
  </div>
</template>

<style scoped>
.endpoint-cell{display:flex;align-items:center;gap:9px;min-width:0}
.endpoint-cell code{overflow:hidden;color:#645248;font-size:12px;font-family:ui-monospace,SFMono-Regular,Consolas,monospace;text-overflow:ellipsis;white-space:nowrap}
.request-detail{max-height:360px;margin:0;overflow:auto;color:#645248;font-size:12px;line-height:1.6;white-space:pre-wrap;word-break:break-all}
.log-error{margin:0 0 12px}
.log-note{display:flex;align-items:flex-start;gap:8px;margin-top:15px;padding:11px 12px;border:1px solid #f5eee7;border-radius:7px;background:#fffdf7;color:#776359}
.log-note>span{display:grid;place-items:center;width:17px;height:17px;flex:none;border-radius:50%;background:#fff2e4;color:#da5415;font-size:10px;font-weight:700}
.log-note p{margin:0;font-size:12px;line-height:1.5}
</style>
