<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { userApi, type EmployeeUser, type UserStatus, type UserType } from '@/api'

const userTypes: UserType[] = ['普通用户', '系统用户', '订餐商户', '预约商户']

const query = ref('')
const typeFilter = ref<UserType | ''>('')
const modalOpen = ref(false)
const editingId = ref<string | null>(null)
const loading = ref(false)
const errorMessage = ref('')
const page = ref(1)
const pageSize = 10
const rows = ref<EmployeeUser[]>([])
const meta = reactive({ page: 1, pageSize, total: 0, totalPages: 0, enabled: 0, disabled: 0, ordinaryUsers: 0, systemUsers: 0, orderingMerchants: 0, reservationMerchants: 0 })
const draft = reactive<{ id: string; name: string; realName: string; avatar: string; gender: string; email: string; phone: string; userType: UserType; username: string; password: string }>({
  id: '',
  name: '',
  realName: '',
  avatar: '',
  gender: '',
  email: '',
  phone: '',
  userType: '普通用户',
  username: '',
  password: '',
})
const pageCount = computed(() => Math.max(1, meta.totalPages))
let loadSequence = 0

async function loadUsers() {
  const sequence = ++loadSequence
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await userApi.list({ keyword: query.value.trim(), userType: typeFilter.value || undefined, page: page.value, pageSize })
    if (sequence !== loadSequence) return
    rows.value = result.data
    Object.assign(meta, result.meta)
  } catch (error) {
    if (sequence === loadSequence) errorMessage.value = error instanceof Error ? error.message : '用户列表加载失败。'
  } finally {
    if (sequence === loadSequence) loading.value = false
  }
}

watch([query, typeFilter], () => {
  page.value = 1
  void loadUsers()
})

watch(() => draft.userType, userType => {
  if (userType === '普通用户') {
    draft.username = ''
    draft.password = ''
  }
})

onMounted(() => { void loadUsers() })

function openCreate() {
  editingId.value = null
  errorMessage.value = ''
  Object.assign(draft, { id: '', name: '', realName: '', avatar: '', gender: '', email: '', phone: '', userType: '普通用户', username: '', password: '' })
  modalOpen.value = true
}

function openEdit(item: EmployeeUser) {
  editingId.value = item.id
  errorMessage.value = ''
  Object.assign(draft, { id: item.id, name: item.name, realName: item.realName || '', avatar: item.avatar || '', gender: item.gender || '', email: item.email || '', phone: item.phone, userType: item.userType, username: item.username || '', password: '' })
  modalOpen.value = true
}

async function saveUser() {
  if (!draft.name.trim()) {
    errorMessage.value = '请填写用户名称。'
    return
  }
  const existing = editingId.value ? rows.value.find(item => item.id === editingId.value) : undefined
  if (draft.userType !== '普通用户' && !draft.username.trim()) {
    errorMessage.value = '后台用户需要设置登录账号。'
    return
  }
  if (draft.userType !== '普通用户' && (!existing || existing.userType === '普通用户') && draft.password.length < 6) {
    errorMessage.value = '后台登录密码至少需要 6 位。'
    return
  }
  if (draft.userType !== '普通用户' && draft.password && draft.password.length < 6) {
    errorMessage.value = '后台登录密码至少需要 6 位。'
    return
  }
  try {
    if (editingId.value) {
      await userApi.update(editingId.value, {
        name: draft.name.trim(),
        realName: draft.realName.trim(),
        avatar: draft.avatar.trim(),
        gender: draft.gender,
        email: draft.email.trim(),
        phone: draft.phone.trim(),
        userType: draft.userType,
        username: draft.userType === '普通用户' ? '' : draft.username.trim(),
        password: draft.password,
      })
    } else {
      await userApi.create({
        name: draft.name.trim(),
        realName: draft.realName.trim(),
        avatar: draft.avatar.trim(),
        gender: draft.gender,
        email: draft.email.trim(),
        phone: draft.phone.trim(),
        userType: draft.userType,
        username: draft.username.trim(),
        password: draft.password,
      })
    }
    Object.assign(draft, { id: '', name: '', realName: '', avatar: '', gender: '', email: '', phone: '', userType: '普通用户', username: '', password: '' })
    editingId.value = null
    modalOpen.value = false
    page.value = 1
    await loadUsers()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '保存用户失败。'
  }
}

async function toggle(item: EmployeeUser) {
  const nextStatus: UserStatus = item.status === 'enabled' ? 'disabled' : 'enabled'
  try {
    await userApi.updateStatus(item.id, nextStatus)
    await loadUsers()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '更新账号状态失败。'
  }
}

async function remove(id: string) {
  try {
    await ElMessageBox.confirm(`确认删除用户 ${id}？`, '删除用户', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    await userApi.remove(id)
    if (rows.value.length === 1 && page.value > 1) page.value -= 1
    await loadUsers()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '删除用户失败。'
  }
}

function changePage(nextPage: number) {
  if (nextPage < 1 || nextPage > pageCount.value || nextPage === page.value) return
  page.value = nextPage
  void loadUsers()
}

function typeTag(userType: UserType): 'info' | 'warning' | 'success' | 'primary' {
  return userType === '系统用户' ? 'warning' : userType === '订餐商户' ? 'success' : userType === '预约商户' ? 'primary' : 'info'
}
</script>

<template>
  <div>
    <div class="page-heading">
      <div><h2>用户管理</h2><p>管理用户账号、类型及食堂服务权限。</p></div>
      <el-button type="primary" @click="openCreate">＋　添加用户</el-button>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-top">普通用户<span class="kpi-icon">♙</span></div><div class="kpi-value">{{ meta.ordinaryUsers }}</div><div class="kpi-bottom">小程序用户</div></div>
      <div class="kpi-card"><div class="kpi-top">系统用户<span class="kpi-icon" style="background:#fff3e7;color:#bc8249">⚙</span></div><div class="kpi-value">{{ meta.systemUsers }}</div><div class="kpi-bottom">后台管理账号</div></div>
      <div class="kpi-card"><div class="kpi-top">订餐商户<span class="kpi-icon" style="background:#edf0e3;color:#71804f">▣</span></div><div class="kpi-value">{{ meta.orderingMerchants }}</div><div class="kpi-bottom">订餐服务商户</div></div>
      <div class="kpi-card"><div class="kpi-top">预约商户<span class="kpi-icon" style="background:#edf4f8;color:#6e91a4">◷</span></div><div class="kpi-value">{{ meta.reservationMerchants }}</div><div class="kpi-bottom">预约服务商户</div></div>
    </div>

    <section class="panel">
      <div class="toolbar">
        <el-input v-model="query" clearable class="search-field" placeholder="搜索编号、名称、真实姓名、邮箱或电话" />
        <el-select v-model="typeFilter" clearable placeholder="全部用户类型" style="width: 170px"><el-option v-for="type in userTypes" :key="type" :label="type" :value="type" /></el-select>
        <span class="toolbar-spacer" />
        <el-button @click="$router.push('/settings')">⇩　批量导入用户</el-button>
        <el-button plain @click="query = ''; typeFilter = ''">重置</el-button>
      </div>
      <p v-if="errorMessage" role="alert" style="margin:0 0 12px;color:#b5491c">{{ errorMessage }}</p>
      <el-table :data="rows" v-loading="loading" empty-text="未找到用户记录" style="width: 100%">
        <el-table-column prop="id" label="用户编号" min-width="145" />
        <el-table-column label="头像" width="82" align="center"><template #default="{ row }"><el-avatar :src="row.avatar || undefined" :size="36">{{ (row.realName || row.name).slice(0, 1) }}</el-avatar></template></el-table-column>
        <el-table-column prop="name" label="用户名称" min-width="120" />
        <el-table-column prop="realName" label="真实姓名" min-width="120"><template #default="{ row }">{{ row.realName || '—' }}</template></el-table-column>
        <el-table-column prop="gender" label="性别" width="90"><template #default="{ row }">{{ row.gender || '—' }}</template></el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="190"><template #default="{ row }">{{ row.email || '—' }}</template></el-table-column>
        <el-table-column prop="openId" label="OpenID" min-width="230"><template #default="{ row }">{{ row.openId || '—' }}</template></el-table-column>
        <el-table-column label="用户类型" min-width="120"><template #default="{ row }"><el-tag :type="typeTag(row.userType)" effect="light">{{ row.userType }}</el-tag></template></el-table-column>
        <el-table-column label="后台登录账号" min-width="150">
          <template #default="{ row }">{{ row.userType === '普通用户' ? '不可登录' : (row.username || '未配置') }}</template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" min-width="130">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column prop="added" label="添加日期" min-width="125" />
        <el-table-column label="账号状态" width="110">
          <template #default="{ row }"><el-tag :type="row.status === 'enabled' ? 'success' : 'info'" effect="light">{{ row.status === 'enabled' ? '已启用' : '已停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" min-width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <template v-if="!row.protectedAccount">
              <el-button link type="primary" @click="toggle(row)">{{ row.status === 'enabled' ? '停用' : '启用' }}</el-button>
              <el-button link type="danger" @click="remove(row.id)">删除</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination"><span>共 {{ meta.total }} 位用户</span><el-pagination background layout="prev, pager, next" :current-page="page" :page-size="pageSize" :total="meta.total" @current-change="changePage" /></div>
    </section>

    <el-dialog v-model="modalOpen" :title="editingId ? '编辑用户' : '添加用户'" width="680px" destroy-on-close>
      <el-form label-position="top">
        <el-row :gutter="16">
          <el-col v-if="editingId" :span="12"><el-form-item label="用户编号"><el-input v-model="draft.id" readonly /></el-form-item></el-col>
          <el-col v-else :span="24"><el-alert title="用户编号将在保存时自动生成。" type="info" :closable="false" /></el-col>
          <el-col :span="12"><el-form-item label="用户名称"><el-input v-model="draft.name" placeholder="用户名称" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="真实姓名"><el-input v-model="draft.realName" placeholder="请输入真实姓名" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="draft.phone" placeholder="手机号" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="性别"><el-select v-model="draft.gender" clearable placeholder="请选择性别" style="width: 100%"><el-option label="男" value="男" /><el-option label="女" value="女" /><el-option label="保密" value="保密" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="draft.email" type="email" placeholder="name@example.com" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="头像地址"><el-input v-model="draft.avatar" placeholder="填写头像图片 URL" /></el-form-item></el-col>
          <el-col :span="24" class="avatar-preview-row"><span>头像预览</span><el-avatar :src="draft.avatar || undefined" :size="48">{{ (draft.realName || draft.name || '用').slice(0, 1) }}</el-avatar></el-col>
          <el-col :span="12"><el-form-item label="用户类型"><el-select v-model="draft.userType" style="width: 100%"><el-option v-for="type in userTypes" :key="type" :label="type" :value="type" /></el-select></el-form-item></el-col>
          <template v-if="draft.userType !== '普通用户'">
            <el-col :span="12"><el-form-item label="后台登录账号"><el-input v-model="draft.username" autocomplete="username" placeholder="用于登录管理后台" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="登录密码"><el-input v-model="draft.password" type="password" show-password autocomplete="new-password" :placeholder="editingId ? '留空表示不修改密码' : '至少 6 位'" /></el-form-item></el-col>
          </template>
          <el-col v-else :span="24"><el-alert title="普通用户没有后台登录权限。" type="info" :closable="false" /></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button @click="modalOpen = false">取消</el-button><el-button type="primary" @click="saveUser">{{ editingId ? '保存修改' : '确认添加' }}</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.avatar-preview-row{display:flex;align-items:center;gap:12px;margin:0 0 8px;color:#776359;font-size:13px}
</style>

