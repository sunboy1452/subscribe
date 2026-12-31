<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dictionaryApi, type DictionaryItem, type SystemDictionary } from '@/api'

const dictionaries = ref<SystemDictionary[]>([])
const activeDictionaryId = ref('')
const loading = ref(false)
const loadingError = ref('')
const groupSearch = ref('')
const itemSearch = ref('')
const itemState = ref<'all' | 'enabled' | 'disabled'>('all')
const groupDialogOpen = ref(false)
const itemDialogOpen = ref(false)
const editingDictionaryId = ref<string | null>(null)
const editingItemId = ref<string | null>(null)
const savingGroup = ref(false)
const savingItem = ref(false)

const groupDraft = reactive({ code: '', name: '', description: '', enabled: true })
const itemDraft = reactive({ label: '', value: '', sortOrder: 0, enabled: true, description: '' })

const activeDictionary = computed(() => dictionaries.value.find(item => item.id === activeDictionaryId.value) || null)
const visibleDictionaries = computed(() => {
  const keyword = groupSearch.value.trim().toLocaleLowerCase()
  if (!keyword) return dictionaries.value
  return dictionaries.value.filter(item => `${item.code} ${item.name} ${item.description || ''}`.toLocaleLowerCase().includes(keyword))
})
const visibleItems = computed(() => {
  const keyword = itemSearch.value.trim().toLocaleLowerCase()
  return (activeDictionary.value?.items || []).filter(item => {
    const matchesKeyword = !keyword || `${item.label} ${item.value} ${item.description || ''}`.toLocaleLowerCase().includes(keyword)
    const matchesState = itemState.value === 'all' || (itemState.value === 'enabled' ? item.enabled : !item.enabled)
    return matchesKeyword && matchesState
  })
})
const stats = computed(() => {
  const items = dictionaries.value.flatMap(dictionary => dictionary.items)
  const usableItems = dictionaries.value.filter(dictionary => dictionary.enabled).flatMap(dictionary => dictionary.items)
  return {
    totalDictionaries: dictionaries.value.length,
    enabledDictionaries: dictionaries.value.filter(dictionary => dictionary.enabled).length,
    totalItems: items.length,
    enabledItems: usableItems.filter(item => item.enabled).length,
  }
})

async function loadDictionaries() {
  loading.value = true
  loadingError.value = ''
  try {
    dictionaries.value = await dictionaryApi.list()
    if (!dictionaries.value.some(item => item.id === activeDictionaryId.value)) {
      activeDictionaryId.value = dictionaries.value[0]?.id || ''
    }
  } catch (error) {
    loadingError.value = error instanceof Error ? error.message : '字典数据加载失败。'
  } finally {
    loading.value = false
  }
}

onMounted(() => { void loadDictionaries() })

function openCreateDictionary() {
  editingDictionaryId.value = null
  Object.assign(groupDraft, { code: '', name: '', description: '', enabled: true })
  groupDialogOpen.value = true
}

function openEditDictionary(dictionary: SystemDictionary) {
  editingDictionaryId.value = dictionary.id
  Object.assign(groupDraft, { code: dictionary.code, name: dictionary.name, description: dictionary.description || '', enabled: dictionary.enabled })
  groupDialogOpen.value = true
}

async function saveDictionary() {
  if (!editingDictionaryId.value && !groupDraft.code.trim()) {
    ElMessage.warning('请填写字典编码。')
    return
  }
  if (!groupDraft.name.trim()) {
    ElMessage.warning('请填写字典名称。')
    return
  }
  savingGroup.value = true
  try {
    if (editingDictionaryId.value) {
      await dictionaryApi.update(editingDictionaryId.value, {
        name: groupDraft.name.trim(),
        description: groupDraft.description.trim(),
        enabled: groupDraft.enabled,
      })
      ElMessage.success('字典分类已更新。')
    } else {
      const created = await dictionaryApi.create({
        code: groupDraft.code.trim(),
        name: groupDraft.name.trim(),
        description: groupDraft.description.trim(),
        enabled: groupDraft.enabled,
      })
      activeDictionaryId.value = created.id
      ElMessage.success('字典分类已创建。')
    }
    groupDialogOpen.value = false
    await loadDictionaries()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存字典分类失败。')
  } finally {
    savingGroup.value = false
  }
}

async function removeDictionary(dictionary: SystemDictionary) {
  try {
    await ElMessageBox.confirm(`删除“${dictionary.name}”后，该分类下的 ${dictionary.itemCount} 条字典项也会一并删除。`, '删除字典分类', {
      type: 'warning',
      confirmButtonText: '删除分类',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await dictionaryApi.remove(dictionary.id)
    if (activeDictionaryId.value === dictionary.id) activeDictionaryId.value = ''
    await loadDictionaries()
    ElMessage.success('字典分类已删除。')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '删除字典分类失败。')
  }
}

function openCreateItem() {
  if (!activeDictionary.value) return
  editingItemId.value = null
  Object.assign(itemDraft, { label: '', value: '', sortOrder: activeDictionary.value.items.length * 10, enabled: true, description: '' })
  itemDialogOpen.value = true
}

function openEditItem(item: DictionaryItem) {
  editingItemId.value = item.id
  Object.assign(itemDraft, { label: item.label, value: item.value, sortOrder: item.sortOrder, enabled: item.enabled, description: item.description || '' })
  itemDialogOpen.value = true
}

function itemPayload() {
  return {
    label: itemDraft.label.trim(),
    value: itemDraft.value.trim(),
    sortOrder: Math.max(0, Math.floor(itemDraft.sortOrder)),
    enabled: itemDraft.enabled,
    description: itemDraft.description.trim(),
  }
}

async function saveItem() {
  if (!activeDictionary.value) return
  if (!itemDraft.label.trim() || !itemDraft.value.trim()) {
    ElMessage.warning('显示名称和字典键值都不能为空。')
    return
  }
  savingItem.value = true
  try {
    if (editingItemId.value) {
      await dictionaryApi.updateItem(activeDictionary.value.id, editingItemId.value, itemPayload())
      ElMessage.success('字典项已更新。')
    } else {
      await dictionaryApi.createItem(activeDictionary.value.id, itemPayload())
      ElMessage.success('字典项已添加。')
    }
    itemDialogOpen.value = false
    await loadDictionaries()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存字典项失败。')
  } finally {
    savingItem.value = false
  }
}

async function toggleItem(item: DictionaryItem, enabled: boolean | string | number) {
  if (!activeDictionary.value) return
  try {
    await dictionaryApi.updateItem(activeDictionary.value.id, item.id, {
      label: item.label,
      value: item.value,
      sortOrder: item.sortOrder,
      enabled: Boolean(enabled),
      description: item.description || '',
    })
    await loadDictionaries()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '更新字典项状态失败。')
  }
}

async function removeItem(item: DictionaryItem) {
  if (!activeDictionary.value) return
  try {
    await ElMessageBox.confirm(`确认删除字典项“${item.label}”吗？`, '删除字典项', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await dictionaryApi.removeItem(activeDictionary.value.id, item.id)
    await loadDictionaries()
    ElMessage.success('字典项已删除。')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '删除字典项失败。')
  }
}
</script>

<template>
  <div>
    <div class="page-heading">
      <div><h2>字典管理</h2><p>维护系统通用选项、业务状态和固定枚举值。</p></div>
      <el-button type="primary" @click="openCreateDictionary">＋　新建字典</el-button>
    </div>

    <div class="kpi-grid dictionary-stats">
      <div class="kpi-card"><div class="kpi-top">字典分类<span class="kpi-icon">▦</span></div><div class="kpi-value">{{ stats.totalDictionaries }}</div><div class="kpi-bottom">全部分类</div></div>
      <div class="kpi-card"><div class="kpi-top">启用分类<span class="kpi-icon">✓</span></div><div class="kpi-value">{{ stats.enabledDictionaries }}</div><div class="kpi-bottom">当前可使用</div></div>
      <div class="kpi-card"><div class="kpi-top">字典项<span class="kpi-icon" style="background:#fff3e7;color:#bc8249">≡</span></div><div class="kpi-value">{{ stats.totalItems }}</div><div class="kpi-bottom">全部键值配置</div></div>
      <div class="kpi-card"><div class="kpi-top">启用字典项<span class="kpi-icon" style="background:#edf0e3;color:#71804f">●</span></div><div class="kpi-value">{{ stats.enabledItems }}</div><div class="kpi-bottom">当前有效选项</div></div>
    </div>

    <p v-if="loadingError" role="alert" class="dictionary-error">{{ loadingError }}</p>
    <div class="dictionary-layout" v-loading="loading">
      <section class="panel dictionary-sidebar">
        <div class="dictionary-panel-heading"><div><h3>字典分类</h3><span>{{ visibleDictionaries.length }} 个分类</span></div><el-button plain size="small" @click="openCreateDictionary">＋ 新增</el-button></div>
        <el-input v-model="groupSearch" clearable placeholder="搜索名称或编码" class="group-search" />
        <div v-if="visibleDictionaries.length" class="dictionary-list">
          <button v-for="dictionary in visibleDictionaries" :key="dictionary.id" type="button" class="dictionary-option" :class="{ 'is-active': activeDictionaryId === dictionary.id }" @click="activeDictionaryId = dictionary.id">
            <div class="dictionary-option-title"><strong>{{ dictionary.name }}</strong><el-tag size="small" :type="dictionary.enabled ? 'success' : 'info'">{{ dictionary.enabled ? '启用' : '停用' }}</el-tag></div>
            <code>{{ dictionary.code }}</code>
            <p>{{ dictionary.description || '暂无说明' }}</p>
            <span class="dictionary-option-count">{{ dictionary.itemCount }} 个字典项</span>
          </button>
        </div>
        <el-empty v-else :description="groupSearch ? '没有匹配的字典' : '还没有字典分类'" :image-size="72" />
      </section>

      <section class="panel dictionary-main">
        <template v-if="activeDictionary">
          <div class="dictionary-detail-heading">
            <div class="dictionary-detail-title">
              <div class="dictionary-name-line"><h3>{{ activeDictionary.name }}</h3><el-tag :type="activeDictionary.enabled ? 'success' : 'info'">{{ activeDictionary.enabled ? '已启用' : '已停用' }}</el-tag></div>
              <div class="dictionary-meta"><code>{{ activeDictionary.code }}</code><span>{{ activeDictionary.description || '未填写说明' }}</span></div>
            </div>
            <div class="dictionary-actions"><el-button @click="openEditDictionary(activeDictionary)">编辑分类</el-button><el-button type="danger" plain @click="removeDictionary(activeDictionary)">删除分类</el-button></div>
          </div>
          <div class="dictionary-table-heading"><div><h4>字典项</h4><span>按排序值从小到大显示</span></div><el-button type="primary" @click="openCreateItem">＋　新增字典项</el-button></div>
          <div class="toolbar dictionary-toolbar">
            <el-input v-model="itemSearch" clearable class="search-field" placeholder="搜索显示名称、键值或说明" />
            <el-select v-model="itemState" style="width: 150px" aria-label="字典项状态筛选">
              <el-option label="全部状态" value="all" />
              <el-option label="已启用" value="enabled" />
              <el-option label="已停用" value="disabled" />
            </el-select>
            <span class="toolbar-spacer" />
            <span class="result-count">显示 {{ visibleItems.length }} / {{ activeDictionary.itemCount }} 项</span>
          </div>
          <el-table :data="visibleItems" empty-text="没有符合条件的字典项" style="width: 100%">
            <el-table-column prop="label" label="显示名称" min-width="150" />
            <el-table-column label="字典键值" min-width="190"><template #default="{ row }"><code class="dictionary-value">{{ row.value }}</code></template></el-table-column>
            <el-table-column prop="sortOrder" label="排序" width="90" align="center" />
            <el-table-column label="状态" width="120"><template #default="{ row }"><el-switch :model-value="row.enabled" aria-label="切换字典项状态" @change="(value: boolean | string | number) => toggleItem(row, value)" /></template></el-table-column>
            <el-table-column prop="description" label="说明" min-width="180"><template #default="{ row }">{{ row.description || '—' }}</template></el-table-column>
            <el-table-column label="操作" width="140" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openEditItem(row)">编辑</el-button><el-button link type="danger" @click="removeItem(row)">删除</el-button></template></el-table-column>
          </el-table>
        </template>
        <el-empty v-else description="请先创建或选择一个字典分类" :image-size="100">
          <el-button type="primary" @click="openCreateDictionary">新建字典</el-button>
        </el-empty>
      </section>
    </div>

    <el-dialog v-model="groupDialogOpen" :title="editingDictionaryId ? '编辑字典分类' : '新建字典分类'" width="520px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="字典编码" required><el-input v-model="groupDraft.code" :disabled="Boolean(editingDictionaryId)" placeholder="例如：ORDER_STATUS" autocomplete="off" /><div class="form-hint">创建后编码固定，用于接口和业务系统引用。</div></el-form-item>
        <el-form-item label="字典名称" required><el-input v-model="groupDraft.name" placeholder="例如：订单状态" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="groupDraft.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="简要说明该字典的用途" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="groupDraft.enabled" active-text="启用" inactive-text="停用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="groupDialogOpen = false">取消</el-button><el-button type="primary" :loading="savingGroup" @click="saveDictionary">保存分类</el-button></template>
    </el-dialog>

    <el-dialog v-model="itemDialogOpen" :title="editingItemId ? '编辑字典项' : '新增字典项'" width="560px" destroy-on-close>
      <el-form label-position="top">
        <div class="item-form-grid">
          <el-form-item label="显示名称" required><el-input v-model="itemDraft.label" placeholder="例如：待处理" /></el-form-item>
          <el-form-item label="字典键值" required><el-input v-model="itemDraft.value" placeholder="例如：pending" /></el-form-item>
          <el-form-item label="排序值"><el-input-number v-model="itemDraft.sortOrder" :min="0" :step="10" controls-position="right" style="width: 100%" /></el-form-item>
          <el-form-item label="状态"><el-switch v-model="itemDraft.enabled" active-text="启用" inactive-text="停用" /></el-form-item>
        </div>
        <el-form-item label="说明"><el-input v-model="itemDraft.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="补充该选项的用途或备注" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="itemDialogOpen = false">取消</el-button><el-button type="primary" :loading="savingItem" @click="saveItem">保存字典项</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.dictionary-stats{margin-bottom:16px}
.dictionary-layout{display:grid;grid-template-columns:minmax(245px,285px) minmax(0,1fr);align-items:start;gap:16px}
.dictionary-sidebar,.dictionary-main{min-height:540px;padding:18px}
.dictionary-panel-heading,.dictionary-detail-heading,.dictionary-table-heading,.dictionary-option-title,.dictionary-name-line{display:flex;align-items:center;justify-content:space-between;gap:12px}
.dictionary-panel-heading{margin-bottom:15px}
.dictionary-panel-heading h3,.dictionary-detail-heading h3,.dictionary-table-heading h4{margin:0;color:#39251e;font-size:15px;font-weight:650}
.dictionary-panel-heading span,.dictionary-table-heading span{display:block;margin-top:5px;color:#776359;font-size:12px}
.group-search{margin-bottom:12px}
.dictionary-list{display:flex;flex-direction:column;gap:8px;max-height:590px;overflow:auto}
.dictionary-option{width:100%;padding:13px;border:1px solid #f5eee7;border-radius:9px;background:#fff;text-align:left;cursor:pointer;transition:border-color .16s,background .16s,box-shadow .16s}
.dictionary-option:hover{border-color:#d5a08f;background:#fffdf7}
.dictionary-option.is-active{border-color:#da5415;background:#fff9f5;box-shadow:0 0 0 2px #fff2e4}
.dictionary-option-title strong{overflow:hidden;color:#39251e;font-size:13px;text-overflow:ellipsis;white-space:nowrap}
.dictionary-option code,.dictionary-meta code{color:#c9420b;font-size:11px;font-family:ui-monospace,SFMono-Regular,Consolas,monospace}
.dictionary-option code{display:block;margin-top:8px}
.dictionary-option p{overflow:hidden;margin:7px 0 9px;color:#776359;font-size:12px;line-height:1.5;text-overflow:ellipsis;white-space:nowrap}
.dictionary-option-count{color:#9b8c82;font-size:11px}
.dictionary-detail-heading{align-items:flex-start;padding-bottom:17px;border-bottom:1px solid #f5eee7}
.dictionary-detail-title{min-width:0}
.dictionary-name-line{justify-content:flex-start}
.dictionary-meta{display:flex;align-items:center;gap:12px;margin-top:8px;color:#776359;font-size:12px}
.dictionary-meta span{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.dictionary-actions{display:flex;flex:none;gap:8px}
.dictionary-table-heading{margin:17px 0 13px}
.dictionary-table-heading h4{font-size:14px}
.dictionary-toolbar{margin-bottom:12px}
.result-count{color:#776359;font-size:12px;white-space:nowrap}
.dictionary-value{display:inline-block;padding:3px 7px;border:1px solid #f5eee7;border-radius:5px;background:#fffdf7;color:#c9420b;font-size:12px;font-family:ui-monospace,SFMono-Regular,Consolas,monospace}
.dictionary-error{margin:0 0 12px;padding:10px 12px;border:1px solid #f1cfc6;border-radius:7px;background:#fff7f4;color:#a94026}
.form-hint{margin-top:5px;color:#776359;font-size:12px;line-height:1.5}
.item-form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 16px}
@media(max-width:1250px){.dictionary-layout{grid-template-columns:245px minmax(0,1fr);gap:12px}.dictionary-main,.dictionary-sidebar{padding:14px}.dictionary-actions{flex-direction:column}.dictionary-toolbar{flex-wrap:wrap}}
</style>
