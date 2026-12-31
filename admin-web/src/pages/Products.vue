<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { productApi, productTypeApi, type Product, type ProductTypeSetting } from '@/api'

const router = useRouter()
const keyword = ref('')
const category = ref('')
const activeFilter = ref<'all' | 'on' | 'off'>('all')
const stockFilter = ref<'all' | 'low' | 'out'>('all')
const page = ref(1)
const pageSize = 20
const rows = ref<Product[]>([])
const productTypes = ref<ProductTypeSetting[]>([
  { name: '热菜', imageUrl: null, sortOrder: 0 },
  { name: '素菜', imageUrl: null, sortOrder: 1 },
  { name: '汤品', imageUrl: null, sortOrder: 2 },
])
const loading = ref(false)
const saving = ref(false)
const bulkOperationLoading = ref(false)
const batchStockDialogOpen = ref(false)
const batchStockSaving = ref(false)
const batchStock = ref(0)
const selectedProducts = ref<Product[]>([])
const statusUpdatingId = ref<number | null>(null)
const imageUploading = ref(false)
const imageInput = ref<HTMLInputElement | null>(null)
const errorMessage = ref('')
const total = ref(0)
const meta = reactive({ page: 1, pageSize, total: 0, totalPages: 0, totalCount: 0, activeCount: 0, lowStockCount: 0, soldCount: 0 })
const pageCount = computed(() => Math.max(1, meta.totalPages))
const draft = reactive({ name: '', category: '热菜', description: '', tag: '', price: 18, stock: 20, active: true, imageUrl: null as string | null })
const editingId = ref<number | null>(null)
const originalImageUrl = ref<string | null>(null)
const modalOpen = ref(false)
let loadSequence = 0

async function loadProducts() {
  const sequence = ++loadSequence
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await productApi.list({
      keyword: keyword.value.trim() || undefined,
      category: category.value || undefined,
      active: activeFilter.value === 'all' ? undefined : activeFilter.value === 'on',
      stockFilter: stockFilter.value === 'all' ? undefined : stockFilter.value === 'low' ? 'LOW' : 'OUT',
      page: page.value,
      pageSize,
    })
    if (sequence !== loadSequence) return
    rows.value = result.data
    selectedProducts.value = []
    Object.assign(meta, result.meta)
    total.value = result.meta.total
  } catch (error) {
    if (sequence === loadSequence) errorMessage.value = error instanceof Error ? error.message : '菜品列表加载失败。'
  } finally {
    if (sequence === loadSequence) loading.value = false
  }
}

async function loadProductTypes() {
  try {
    productTypes.value = await productTypeApi.list()
    if (!editingId.value && !productTypes.value.some(type => type.name === draft.category)) {
      draft.category = productTypes.value[0]?.name ?? ''
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '菜品类型加载失败。')
  }
}

function categoryImage(categoryName: string) {
  return productTypes.value.find(type => type.name === categoryName)?.imageUrl ?? null
}

function categoryFallbackIcon(categoryName: string) {
  return categoryName === '热菜' ? '🍲' : categoryName === '素菜' ? '🥦' : categoryName === '汤品' ? '🍵' : '🍽️'
}

onMounted(() => {
  void loadProducts()
  void loadProductTypes()
})

watch([keyword, category, activeFilter, stockFilter], () => {
  if (page.value !== 1) page.value = 1
  else void loadProducts()
})
watch(page, () => { void loadProducts() })

function edit(product?: Product) {
  editingId.value = product?.id ?? null
  originalImageUrl.value = product?.imageUrl ?? null
  Object.assign(draft, product
    ? { name: product.name, category: product.category, description: product.description ?? '', tag: product.tag ?? '', price: product.price, stock: product.stock, active: product.active, imageUrl: product.imageUrl }
    : { name: '', category: productTypes.value[0]?.name ?? '', description: '', tag: '', price: 18, stock: 20, active: true, imageUrl: null })
  modalOpen.value = true
}

function chooseMainImage() {
  imageInput.value?.click()
}

async function handleMainImageChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) {
    ElMessage.warning('菜品图片仅支持 PNG、JPEG 或 WebP 格式。')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('菜品图片不能超过 2 MB。')
    return
  }
  imageUploading.value = true
  try {
    const result = await productApi.uploadImage(file)
    const previousImage = draft.imageUrl
    draft.imageUrl = result.imageUrl
    if (previousImage && previousImage !== originalImageUrl.value) void cleanupImage(previousImage)
    ElMessage.success('菜品主图已上传。')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '菜品图片上传失败。')
  } finally {
    imageUploading.value = false
  }
}

async function cleanupImage(imageUrl: string) {
  try {
    await productApi.removeUnusedImage(imageUrl)
  } catch {
    // The image may still be shared by another dish or category.
  }
}

function removeMainImage() {
  const previousImage = draft.imageUrl
  draft.imageUrl = null
  if (previousImage && previousImage !== originalImageUrl.value) void cleanupImage(previousImage)
}

function cleanupUncommittedImage() {
  const currentImage = draft.imageUrl
  if (currentImage && currentImage !== originalImageUrl.value) void cleanupImage(currentImage)
}

function beforeCloseDialog(done: () => void) {
  if (saving.value || imageUploading.value) return
  done()
}

async function save() {
  if (imageUploading.value) return
  const name = draft.name.trim()
  if (!name) { ElMessage.warning('请输入菜品名称。'); return }
  const creating = editingId.value === null
  const oldImageUrl = originalImageUrl.value
  saving.value = true
  try {
    const payload = {
      name,
      category: draft.category,
      description: draft.description.trim(),
      tag: draft.tag.trim(),
      price: draft.price,
      stock: draft.stock,
      imageUrl: draft.imageUrl,
      active: draft.stock > 0 && draft.active,
    }
    const productId = editingId.value
    if (productId === null) await productApi.create(payload)
    else await productApi.update(productId, payload)
    originalImageUrl.value = payload.imageUrl
    if (oldImageUrl && oldImageUrl !== payload.imageUrl) await cleanupImage(oldImageUrl)
    modalOpen.value = false
    ElMessage.success(creating ? (payload.active ? '菜品已保存并上架到菜品目录。' : '菜品已保存为已下架。') : '菜品信息已保存。')
    await loadProducts()
    if (creating && payload.active) {
      try {
        await ElMessageBox.confirm('菜品目录已上架。要继续把它加入某个日期和餐次的点餐菜单吗？', '继续安排餐单', {
          confirmButtonText: '去菜单编排', cancelButtonText: '稍后处理', type: 'success',
        })
        await router.push('/weekly-menu')
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') throw error
      }
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '菜品保存失败。')
  } finally {
    saving.value = false
  }
}

async function remove(id: number) {
  const imageUrl = rows.value.find(product => product.id === id)?.imageUrl
  try {
    await ElMessageBox.confirm('确定删除这道菜品吗？如果已排入菜单，相关菜单会自动转为草稿并移除这道菜。', '删除菜品', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
    await productApi.remove(id)
    if (imageUrl) await cleanupImage(imageUrl)
    ElMessage.success('菜品已删除。')
    if (rows.value.length === 1 && page.value > 1) page.value -= 1
    else await loadProducts()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error instanceof Error ? error.message : '菜品删除失败。')
  }
}

async function toggle(product: Product, value: string | number | boolean) {
  statusUpdatingId.value = product.id
  try {
    await productApi.updateStatus(product.id, Boolean(value))
    await loadProducts()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '菜品状态更新失败。')
  } finally {
    statusUpdatingId.value = null
  }
}

async function setAllStatus(active: boolean) {
  if (meta.totalCount === 0) return
  const label = active ? '全部上架' : '全部下架'
  try {
    await ElMessageBox.confirm(active ? '将上架所有有库存的菜品，确认继续吗？' : '将下架所有在售菜品，确认继续吗？', label, { type: 'warning', confirmButtonText: label, cancelButtonText: '取消' })
    bulkOperationLoading.value = true
    const result = await productApi.setAllStatus(active)
    showBulkResult(label, result)
    await loadProducts()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error instanceof Error ? error.message : `${label}失败。`)
  } finally {
    bulkOperationLoading.value = false
  }
}

function showBulkResult(label: string, result: { updatedCount: number; skippedCount: number; offShelfCount?: number }) {
  const skipped = result.skippedCount ? `，跳过 ${result.skippedCount} 道库存为 0 的菜品` : ''
  const offShelf = 'offShelfCount' in result && result.offShelfCount ? `，其中 ${result.offShelfCount} 道因库存清零自动下架` : ''
  ElMessage.success(`${label}完成：更新 ${result.updatedCount} 道菜品${skipped}${offShelf}。`)
}

async function setSelectedStatus(active: boolean) {
  const selected = [...selectedProducts.value]
  if (!selected.length) {
    ElMessage.warning('请先勾选菜品。')
    return
  }
  const label = active ? '批量上架' : '批量下架'
  try {
    await ElMessageBox.confirm(`将${label === '批量上架' ? '上架' : '下架'}勾选的 ${selected.length} 道菜品，确认继续吗？`, label, { type: 'warning', confirmButtonText: label, cancelButtonText: '取消' })
    bulkOperationLoading.value = true
    const result = await productApi.updateBatchStatus(selected.map(product => product.id), active)
    showBulkResult(label, result)
    await loadProducts()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error instanceof Error ? error.message : `${label}失败。`)
  } finally {
    bulkOperationLoading.value = false
  }
}

function openBatchStockDialog() {
  if (!selectedProducts.value.length) {
    ElMessage.warning('请先勾选菜品。')
    return
  }
  batchStock.value = selectedProducts.value[0].stock
  batchStockDialogOpen.value = true
}

async function saveBatchStock() {
  const selected = [...selectedProducts.value]
  if (!selected.length) {
    batchStockDialogOpen.value = false
    ElMessage.warning('请先勾选菜品。')
    return
  }
  batchStockSaving.value = true
  try {
    const result = await productApi.updateBatchStock(selected.map(product => product.id), batchStock.value)
    batchStockDialogOpen.value = false
    showBulkResult('批量修改库存', result)
    await loadProducts()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '批量修改库存失败。')
  } finally {
    batchStockSaving.value = false
  }
}

async function handleBatchCommand(command: string | number | object) {
  if (typeof command !== 'string') return
  if (command === 'all-on') await setAllStatus(true)
  else if (command === 'all-off') await setAllStatus(false)
  else if (command === 'selected-on') await setSelectedStatus(true)
  else if (command === 'selected-off') await setSelectedStatus(false)
  else if (command === 'selected-stock') openBatchStockDialog()
}

function handleSelectionChange(selection: Product[]) {
  selectedProducts.value = selection
}

function changePage(nextPage: number) {
  if (nextPage < 1 || nextPage > pageCount.value || nextPage === page.value) return
  page.value = nextPage
}

</script>

<template>
  <div>
    <div class="page-heading">
      <div><h2>菜品管理</h2><p>管理菜品信息与供应库存；菜单按系统配置的日期单独编排，菜品目录在各日期间共享。</p></div>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-top">全部菜品<span class="kpi-icon">◉</span></div><div class="kpi-value">{{ meta.totalCount }}</div><div class="kpi-bottom">当前已维护菜品</div></div>
      <div class="kpi-card"><div class="kpi-top">在售菜品<span class="kpi-icon">✓</span></div><div class="kpi-value">{{ meta.activeCount }}</div><div class="kpi-bottom">正常供应中</div></div>
      <div class="kpi-card"><div class="kpi-top">库存预警<span class="kpi-icon" style="background:#fff3e7;color:#bc8249">!</span></div><div class="kpi-value">{{ meta.lowStockCount }}</div><div class="kpi-bottom">库存少于 10 份</div></div>
      <div class="kpi-card"><div class="kpi-top">累计售出<span class="kpi-icon" style="background:#edf4f8;color:#6e91a4">↗</span></div><div class="kpi-value">{{ meta.soldCount }}</div><div class="kpi-bottom">份菜品</div></div>
    </div>

    <section class="panel">
      <div class="toolbar">
        <el-input v-model="keyword" clearable class="search-field" placeholder="搜索菜品名称" />
        <el-select v-model="category" clearable placeholder="全部分类" style="width: 150px"><el-option v-for="type in productTypes" :key="type.name" :label="type.name" :value="type.name" /></el-select>
        <el-select v-model="activeFilter" placeholder="全部状态" style="width: 130px"><el-option label="全部状态" value="all" /><el-option label="在售" value="on" /><el-option label="已下架" value="off" /></el-select>
        <el-select v-model="stockFilter" placeholder="全部库存" style="width: 130px"><el-option label="全部库存" value="all" /><el-option label="库存偏低" value="low" /><el-option label="已售罄" value="out" /></el-select>
        <span class="toolbar-spacer" />
        <el-button plain :loading="loading" @click="loadProducts">刷新</el-button>
        <el-dropdown trigger="click" :disabled="loading || bulkOperationLoading" @command="handleBatchCommand">
          <el-button class="batch-dropdown-button" :loading="bulkOperationLoading"><span>批量操作</span><span class="batch-dropdown-chevron" aria-hidden="true" /></el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="all-on" :disabled="meta.totalCount === 0">全部上架</el-dropdown-item>
              <el-dropdown-item command="all-off" :disabled="meta.totalCount === 0">全部下架</el-dropdown-item>
              <el-dropdown-item command="selected-on" :disabled="selectedProducts.length === 0" divided>批量上架（{{ selectedProducts.length }}）</el-dropdown-item>
              <el-dropdown-item command="selected-off" :disabled="selectedProducts.length === 0">批量下架（{{ selectedProducts.length }}）</el-dropdown-item>
              <el-dropdown-item command="selected-stock" :disabled="selectedProducts.length === 0">批量修改库存（{{ selectedProducts.length }}）</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button type="primary" @click="edit()">＋　新增菜品</el-button>
      </div>
      <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" class="products-error" />
      <el-table :data="rows" v-loading="loading" empty-text="暂无菜品" style="width: 100%" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column label="菜品名称" min-width="200"><template #default="{ row }"><el-image v-if="row.imageUrl || categoryImage(row.category)" class="product-main-thumb" :src="row.imageUrl || categoryImage(row.category) || ''" :preview-src-list="[row.imageUrl || categoryImage(row.category) || '']" preview-teleported fit="cover"><template #error><span class="product-thumb">{{ categoryFallbackIcon(row.category) }}</span></template></el-image><span v-else class="product-thumb">{{ categoryFallbackIcon(row.category) }}</span><span class="row-primary">{{ row.name }}</span></template></el-table-column>
        <el-table-column prop="category" label="分类" width="110" />
        <el-table-column label="单价" width="120"><template #default="{ row }">¥{{ row.price.toFixed(2) }}</template></el-table-column>
        <el-table-column label="剩余库存" width="140"><template #default="{ row }"><span :class="row.stock < 10 ? 'low-stock' : ''">{{ row.stock }} 份</span><span v-if="row.stock < 10" class="row-secondary low-stock">库存偏低</span></template></el-table-column>
        <el-table-column label="累计销量" width="120"><template #default="{ row }">{{ row.sold }} 份</template></el-table-column>
        <el-table-column label="售卖状态" width="150"><template #default="{ row }"><el-switch :model-value="row.active" :loading="statusUpdatingId === row.id" :disabled="row.stock <= 0" @change="(value: string | number | boolean) => toggle(row, value)" /><el-tag class="toggle-label" :type="row.active ? 'success' : 'info'" size="small">{{ row.active ? '在售' : '已下架' }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="edit(row)">编辑</el-button><el-button link type="danger" @click="remove(row.id)">删除</el-button></template></el-table-column>
      </el-table>
      <div class="pagination"><span>共 {{ total }} 道菜品</span><el-pagination background layout="prev, pager, next" :current-page="page" :page-size="pageSize" :total="total" @current-change="changePage" /></div>
    </section>

    <el-dialog v-model="modalOpen" :title="editingId === null ? '新增菜品' : '编辑菜品'" width="560px" :before-close="beforeCloseDialog" @close="cleanupUncommittedImage">
      <el-form label-position="top">
        <el-row :gutter="16">
          <el-col :span="24"><el-form-item label="菜品名称"><el-input v-model="draft.name" maxlength="80" placeholder="例如：香菇滑鸡" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="菜品分类"><el-select v-model="draft.category" style="width: 100%"><el-option v-for="type in productTypes" :key="type.name" :label="type.name" :value="type.name" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="单价（元）"><el-input-number v-model="draft.price" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="供应库存（份）"><el-input-number v-model="draft.stock" :min="0" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="展示标签（选填）"><el-input v-model="draft.tag" maxlength="32" placeholder="例如：招牌 / 微辣" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="菜品描述（选填）"><el-input v-model="draft.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="介绍口味、食材或份量" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="菜品主图"><div class="main-image-editor"><el-image v-if="draft.imageUrl" class="main-image-preview" :src="draft.imageUrl" fit="cover" :preview-src-list="[draft.imageUrl]" preview-teleported /><div v-else class="main-image-placeholder"><span>＋</span><small>菜品主图</small></div><div class="main-image-actions"><input ref="imageInput" class="main-image-input" type="file" accept="image/png,image/jpeg,image/webp" @change="handleMainImageChange"><el-button plain :loading="imageUploading" :disabled="imageUploading" @click="chooseMainImage">{{ draft.imageUrl ? '更换主图' : '上传主图' }}</el-button><el-button v-if="draft.imageUrl" link type="danger" :disabled="imageUploading" @click="removeMainImage">移除图片</el-button><span class="form-hint">仅上传一张，支持 PNG、JPEG、WebP，最大 2 MB。</span></div></div></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="菜品目录状态"><el-switch v-model="draft.active" :disabled="draft.stock <= 0" /><span class="form-hint">库存为 0 会自动下架；补充库存后仍需手动上架。上架到菜品目录后，还要在菜单编排中加入日期和餐次并发布，顾客才能点餐。</span></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button :disabled="saving || imageUploading" @click="modalOpen = false">取消</el-button><el-button type="primary" :loading="saving" :disabled="imageUploading" @click="save">保存菜品</el-button></template>
    </el-dialog>
    <el-dialog v-model="batchStockDialogOpen" title="批量修改库存" width="420px">
      <el-form label-position="top"><el-form-item :label="`将 ${selectedProducts.length} 道勾选菜品的库存统一设置为`"><el-input-number v-model="batchStock" :min="0" :precision="0" controls-position="right" style="width: 100%" /></el-form-item></el-form>
      <template #footer><el-button @click="batchStockDialogOpen = false">取消</el-button><el-button type="primary" :loading="batchStockSaving" @click="saveBatchStock">确认修改</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar{flex-wrap:wrap}
.batch-dropdown-button{position:relative;width:126px;justify-content:center;padding-right:34px;padding-left:16px}
.batch-dropdown-button>span:first-child{width:100%;text-align:center}
.batch-dropdown-chevron{position:absolute;top:50%;right:15px;width:7px;height:7px;margin-top:-5px;border-right:1.5px solid currentColor;border-bottom:1.5px solid currentColor;transform:rotate(45deg);transition:transform .18s ease}
.product-thumb{display:inline-grid;place-items:center;width:36px;height:36px;margin-right:9px;border-radius:8px;background:#fff2e4;font-size:17px;vertical-align:middle}
.product-main-thumb{width:36px;height:36px;margin-right:9px;border-radius:8px;vertical-align:middle}
.main-image-editor{display:flex;align-items:center;gap:14px;width:100%}
.main-image-preview,.main-image-placeholder{width:112px;height:112px;flex:none;border:1px solid #ede5dd;border-radius:9px;background:#fffdf7}
.main-image-placeholder{display:flex;align-items:center;justify-content:center;flex-direction:column;gap:4px;color:#ad8067;font-size:24px}
.main-image-placeholder small{font-size:11px}
.main-image-actions{display:flex;align-items:flex-start;gap:8px;flex-direction:column}
.main-image-input{display:none}
.low-stock{color:#c4824a}
.toggle-label{margin-left:8px}
.page-heading{margin-bottom:18px}
.form-hint{color:#918174;font-size:11px}
.form-hint{margin-left:10px}
.products-error{margin:0 0 12px}
</style>
