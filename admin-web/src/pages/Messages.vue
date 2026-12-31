<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { announcementApi, type Announcement, type AnnouncementStatus } from '@/api'
import { feedback } from '@/data'

const tab = ref('公告管理')
const noticeModal = ref(false)
const replyId = ref<string | null>(null)
const noticeSearch = ref('')
const noticeType = ref('全部类型')
const noticeStatus = ref<'ALL' | AnnouncementStatus>('ALL')
const feedbackType = ref('全部反馈类型')
const feedbackStatus = ref('全部处理状态')
const noticeRows = ref<Announcement[]>([])
const noticeTotal = ref(0)
const noticePage = ref(1)
const noticePageSize = 20
const noticeLoading = ref(false)
const noticeError = ref('')
const saving = ref(false)
const editingNoticeId = ref<number | null>(null)
const draftStatus = ref<AnnouncementStatus>('DRAFT')
const draft = reactive({ title: '', type: '食堂公告', content: '' })
const reply = ref('')
let loadSequence = 0

const feedbackRows = computed(() => feedback.filter(item => (feedbackType.value === '全部反馈类型' || item.type === feedbackType.value) && (feedbackStatus.value === '全部处理状态' || item.state === feedbackStatus.value)))

async function loadNotices() {
  const sequence = ++loadSequence
  noticeLoading.value = true
  noticeError.value = ''
  try {
    const result = await announcementApi.list({
      keyword: noticeSearch.value.trim() || undefined,
      type: noticeType.value === '全部类型' ? undefined : noticeType.value,
      status: noticeStatus.value === 'ALL' ? undefined : noticeStatus.value,
      page: noticePage.value,
      pageSize: noticePageSize,
    })
    if (sequence === loadSequence) {
      noticeRows.value = result.data
      noticeTotal.value = result.meta.total
    }
  } catch (error) {
    if (sequence === loadSequence) noticeError.value = error instanceof Error ? error.message : '公告列表加载失败。'
  } finally {
    if (sequence === loadSequence) noticeLoading.value = false
  }
}

watch([noticeSearch, noticeType, noticeStatus], () => {
  noticePage.value = 1
  void loadNotices()
})

onMounted(() => { void loadNotices() })

function openCreate() {
  editingNoticeId.value = null
  draftStatus.value = 'DRAFT'
  Object.assign(draft, { title: '', type: '食堂公告', content: '' })
  noticeModal.value = true
}

function openEdit(item: Announcement) {
  editingNoticeId.value = item.id
  draftStatus.value = item.status
  Object.assign(draft, { title: item.title, type: item.type, content: item.content })
  noticeModal.value = true
}

async function saveNotice(status = draftStatus.value) {
  if (!draft.title.trim()) { ElMessage.warning('请输入公告标题。'); return }
  if (!draft.content.trim()) { ElMessage.warning('请输入公告内容。'); return }
  const payload = { title: draft.title.trim(), type: draft.type, content: draft.content.trim(), status }
  saving.value = true
  try {
    if (editingNoticeId.value === null) await announcementApi.create(payload)
    else await announcementApi.update(editingNoticeId.value, payload)
    noticeModal.value = false
    ElMessage.success(status === 'PUBLISHED' ? '公告已发布。' : status === 'OFFLINE' ? '公告已保存。' : '公告草稿已保存。')
    await loadNotices()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存公告失败。')
  } finally {
    saving.value = false
  }
}

async function toggleNotice(item: Announcement) {
  const status: AnnouncementStatus = item.status === 'PUBLISHED' ? 'OFFLINE' : 'PUBLISHED'
  try {
    await announcementApi.updateStatus(item.id, status)
    ElMessage.success(status === 'PUBLISHED' ? '公告已发布。' : '公告已下线。')
    await loadNotices()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '更新公告状态失败。')
  }
}

async function removeNotice(id: number) {
  try {
    await ElMessageBox.confirm('确定删除这条公告吗？', '删除公告', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch {
    return
  }
  try {
    await announcementApi.remove(id)
    ElMessage.success('公告已删除。')
    if (noticeRows.value.length === 1 && noticePage.value > 1) noticePage.value -= 1
    await loadNotices()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '删除公告失败。')
  }
}

function changeNoticePage(page: number) {
  noticePage.value = page
  void loadNotices()
}

function noticeStatusLabel(status: AnnouncementStatus) {
  return status === 'PUBLISHED' ? '已发布' : status === 'OFFLINE' ? '已下线' : '草稿'
}

function noticeDate(item: Announcement) {
  const value = item.publishedAt || item.createdAt
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

function sendReply(id: string) {
  const item = feedback.find(entry => entry.id === id)
  if (!reply.value.trim()) { ElMessage.warning('请输入反馈处理备注。'); return }
  if (item) item.state = '已处理'
  reply.value = ''
  replyId.value = null
  ElMessage.success('反馈已标记为处理完成。')
}
</script>

<template>
  <div>
    <div class="page-heading"><div><h2>公告与反馈</h2><p>发布食堂通知，查看员工建议并跟进处理。</p></div><el-button v-if="tab === '公告管理'" type="primary" @click="openCreate">＋　新建公告</el-button></div>
    <section class="panel">
      <el-tabs v-model="tab" class="message-tabs">
        <el-tab-pane name="公告管理" :label="`公告管理 (${noticeTotal})`">
          <div class="toolbar"><el-input v-model="noticeSearch" clearable class="search-field" placeholder="搜索公告标题" /><el-select v-model="noticeType" style="width: 150px"><el-option label="全部类型" value="全部类型" /><el-option label="食堂公告" value="食堂公告" /><el-option label="菜单通知" value="菜单通知" /><el-option label="意见征集" value="意见征集" /></el-select><el-select v-model="noticeStatus" style="width: 150px"><el-option label="全部状态" value="ALL" /><el-option label="已发布" value="PUBLISHED" /><el-option label="已下线" value="OFFLINE" /><el-option label="草稿" value="DRAFT" /></el-select><span class="toolbar-spacer" /><el-button plain @click="noticeSearch = ''; noticeType = '全部类型'; noticeStatus = 'ALL'">重置</el-button></div>
          <el-alert v-if="noticeError" :title="noticeError" type="error" :closable="false" class="notice-error" />
          <el-table v-loading="noticeLoading" :data="noticeRows" empty-text="暂无公告" style="width: 100%">
            <el-table-column prop="title" label="公告标题" min-width="190" />
            <el-table-column prop="content" label="公告内容" min-width="240" show-overflow-tooltip />
            <el-table-column prop="type" label="公告类型" min-width="120" />
            <el-table-column label="发布时间" min-width="180"><template #default="{ row }">{{ noticeDate(row) }}</template></el-table-column>
            <el-table-column prop="reads" label="阅读人数" width="100" />
            <el-table-column label="状态" width="100"><template #default="{ row }"><el-tag :type="row.status === 'PUBLISHED' ? 'success' : row.status === 'DRAFT' ? 'warning' : 'info'">{{ noticeStatusLabel(row.status) }}</el-tag></template></el-table-column>
            <el-table-column label="操作" width="190" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openEdit(row)">编辑</el-button><el-button link type="primary" @click="toggleNotice(row)">{{ row.status === 'PUBLISHED' ? '下线' : '发布' }}</el-button><el-button link type="danger" @click="removeNotice(row.id)">删除</el-button></template></el-table-column>
          </el-table>
          <div v-if="noticeTotal > noticePageSize" class="notice-pagination"><el-pagination background layout="prev, pager, next, total" :current-page="noticePage" :page-size="noticePageSize" :total="noticeTotal" @current-change="changeNoticePage" /></div>
        </el-tab-pane>
        <el-tab-pane name="员工反馈" :label="`员工反馈 (${feedback.filter(item => item.state === '待回复').length} 待处理)`">
          <div class="toolbar"><el-select v-model="feedbackType" style="width: 170px"><el-option label="全部反馈类型" value="全部反馈类型" /><el-option label="菜品建议" value="菜品建议" /><el-option label="服务反馈" value="服务反馈" /></el-select><el-select v-model="feedbackStatus" style="width: 170px"><el-option label="全部处理状态" value="全部处理状态" /><el-option label="待回复" value="待回复" /><el-option label="已处理" value="已处理" /></el-select></div>
          <div v-if="feedbackRows.length" class="feedback-list"><article v-for="item in feedbackRows" :key="item.id" class="feedback-card"><div class="feedback-top"><div><span class="feedback-title">{{ item.type }}</span><span class="feedback-id">{{ item.id }}</span></div><el-tag :type="item.state === '待回复' ? 'warning' : 'success'">{{ item.state }}</el-tag></div><p>{{ item.content }}</p><div class="feedback-foot"><span>{{ item.name }} · {{ item.date }}</span><el-button link type="primary" @click="replyId = replyId === item.id ? null : item.id">{{ item.state === '待回复' ? '回复反馈' : '查看记录' }}</el-button></div><div v-if="replyId === item.id" class="reply-box"><el-input v-model="reply" type="textarea" :rows="2" placeholder="输入处理备注，本地演示不会发送通知" /><el-button type="primary" @click="sendReply(item.id)">标记为已处理</el-button></div></article></div><el-empty v-else description="暂无匹配的反馈" />
        </el-tab-pane>
      </el-tabs>
    </section>
    <el-dialog v-model="noticeModal" :title="editingNoticeId === null ? '新建食堂公告' : '编辑食堂公告'" width="560px" destroy-on-close>
      <el-form label-position="top"><el-form-item label="公告标题"><el-input v-model="draft.title" maxlength="120" show-word-limit placeholder="输入公告标题" /></el-form-item><el-form-item label="公告类型"><el-select v-model="draft.type" style="width: 100%"><el-option label="食堂公告" value="食堂公告" /><el-option label="菜单通知" value="菜单通知" /><el-option label="意见征集" value="意见征集" /></el-select></el-form-item><el-form-item label="公告内容"><el-input v-model="draft.content" type="textarea" :rows="7" maxlength="20000" show-word-limit placeholder="填写公告内容" /></el-form-item></el-form>
      <template #footer><el-button @click="noticeModal = false">取消</el-button><template v-if="editingNoticeId === null"><el-button :loading="saving" @click="saveNotice('DRAFT')">保存草稿</el-button><el-button type="primary" :loading="saving" @click="saveNotice('PUBLISHED')">发布公告</el-button></template><el-button v-else type="primary" :loading="saving" @click="saveNotice()">保存修改</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.feedback-list{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:13px}.feedback-card{padding:16px;border:1px solid #f5eee7;border-radius:8px}.feedback-top,.feedback-foot{display:flex;align-items:center;justify-content:space-between}.feedback-title{font-size:14px;font-weight:650}.feedback-id{margin-left:9px;color:#9b8c82;font-size:12px}.feedback-card p{min-height:32px;margin:13px 0;color:#645248;font-size:14px;line-height:1.6}.feedback-foot{color:#9b8c82;font-size:12px}.reply-box{display:flex;gap:9px;align-items:flex-end;margin-top:12px}.reply-box .el-button{flex:none}.message-tabs :deep(.el-tabs__content){padding-top:8px}.notice-error{margin:0 0 12px}.notice-pagination{display:flex;justify-content:flex-end;margin-top:18px}
</style>
