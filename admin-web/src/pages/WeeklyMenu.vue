<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { menuApi, productApi, productTypeApi, systemConfigurationApi, type MealPeriod, type MealTimeRange, type MenuScheduleDay, type MenuSaleMode, type Product, type ProductTypeSetting, type SystemConfiguration } from '@/api'

interface MealView {
  key: MealPeriod
  label: string
  timeLabel: string
  schedule?: MenuScheduleDay
}

interface DayView {
  key: string
  saleDayKey: string
  label: string
  date: string
  isToday: boolean
  exists: boolean
  meals: MealView[]
}

const mealLabels: { key: MealPeriod; label: string }[] = [
  { key: 'BREAKFAST', label: '早餐' },
  { key: 'LUNCH', label: '中餐' },
  { key: 'DINNER', label: '晚餐' },
  { key: 'LATE_NIGHT', label: '夜宵' },
]
const today = new Date()
const formatDate = (date: Date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
const formatTime = (value: string) => value.slice(0, 5)
const formatRange = (range: MealTimeRange | null) => range ? `${formatTime(range.startTime)}—${formatTime(range.endTime)}` : ''
const periodKey = (saleDayKey: string, mealPeriod: MealPeriod) => `${saleDayKey}:${mealPeriod}`
const week = ref(formatDate(today))
const month = ref(`${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`)
const saleMode = ref<MenuSaleMode>('WEEKLY')
const weeklySaleDays = ref([1, 2, 3, 4, 5, 6, 7])
const monthlySaleDays = ref(Array.from({ length: 31 }, (_, index) => index + 1))
const mealPeriods = ref<Record<MealPeriod, MealTimeRange | null>>({
  BREAKFAST: null,
  LUNCH: { startTime: '11:00:00', endTime: '14:00:00' },
  DINNER: { startTime: '17:00:00', endTime: '20:00:00' },
  LATE_NIGHT: null,
})
const scheduleDays = ref<MenuScheduleDay[]>([])
const persistedSchedules = ref<MenuScheduleDay[]>([])
const productCatalog = ref<Product[]>([])
const productTypes = ref<ProductTypeSetting[]>([])
const dirtyKeys = ref<string[]>([])
const loading = ref(true)
const loadError = ref('')
const savingKey = ref('')
const publishingKey = ref('')
const publishingAll = ref(false)
const cancelingAll = ref(false)
const editing = ref<{ saleDayKey: string; mealPeriod: MealPeriod } | null>(null)
const choice = ref<number[]>([])
const selectedRemovalIds = ref<Record<string, number[]>>({})

const mealOptions = computed(() => mealLabels.filter(meal => mealPeriods.value[meal.key] !== null))
const scheduleByKey = computed(() => new Map(scheduleDays.value.map(day => [periodKey(day.saleDayKey, day.mealPeriod), day])))
const displayDays = computed<DayView[]>(() => {
  const buildMeals = (saleDayKey: string): MealView[] => mealOptions.value.map((meal) => {
    const range = mealPeriods.value[meal.key]
    return {
      ...meal,
      timeLabel: formatRange(range),
      schedule: scheduleByKey.value.get(periodKey(saleDayKey, meal.key)),
    }
  })

  if (saleMode.value === 'WEEKLY') {
    const selectedDate = new Date(`${week.value}T12:00:00`)
    const monday = new Date(selectedDate)
    monday.setDate(selectedDate.getDate() - (selectedDate.getDay() + 6) % 7)
    return [...weeklySaleDays.value].sort((a, b) => a - b).map((dayNumber) => {
      const date = new Date(monday)
      date.setDate(monday.getDate() + dayNumber - 1)
      const saleDayKey = `week-${dayNumber}`
      return {
        key: saleDayKey,
        saleDayKey,
        label: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'][dayNumber - 1],
        date: `${date.getMonth() + 1}.${String(date.getDate()).padStart(2, '0')}`,
        isToday: formatDate(date) === formatDate(today),
        exists: true,
        meals: buildMeals(saleDayKey),
      }
    })
  }

  const [year, monthNumber] = month.value.split('-').map(Number)
  const daysInMonth = new Date(year, monthNumber, 0).getDate()
  return [...monthlySaleDays.value].sort((a, b) => a - b).map((dayNumber) => {
    const saleDayKey = `month-${dayNumber}`
    const exists = dayNumber <= daysInMonth
    const date = new Date(year, monthNumber - 1, Math.min(dayNumber, daysInMonth), 12)
    return {
      key: saleDayKey,
      saleDayKey,
      label: `${dayNumber}日`,
      date: exists ? `${monthNumber}.${String(dayNumber).padStart(2, '0')}` : '本月无此日',
      isToday: exists && formatDate(date) === formatDate(today),
      exists,
      meals: buildMeals(saleDayKey),
    }
  })
})
const scheduleTitle = computed(() => saleMode.value === 'WEEKLY' ? '每周循环菜单' : '每月日期菜单')
const scheduleRange = computed(() => {
  if (saleMode.value === 'MONTHLY_DATE') {
    const [year, monthNumber] = month.value.split('-').map(Number)
    return `${year}年${monthNumber}月预览`
  }
  const selectedDate = new Date(`${week.value}T12:00:00`)
  const monday = new Date(selectedDate)
  monday.setDate(selectedDate.getDate() - (selectedDate.getDay() + 6) % 7)
  const sunday = new Date(monday)
  sunday.setDate(monday.getDate() + 6)
  return `${monday.getFullYear()}年${monday.getMonth() + 1}.${String(monday.getDate()).padStart(2, '0')} — ${sunday.getMonth() + 1}.${String(sunday.getDate()).padStart(2, '0')}`
})
const scheduleCount = computed(() => displayDays.value.reduce((sum, day) => sum + day.meals.length, 0))
const publishedCount = computed(() => scheduleDays.value.filter(day => day.status === 'PUBLISHED' && !dirtyKeys.value.includes(periodKey(day.saleDayKey, day.mealPeriod))).length)
const publishableCount = computed(() => scheduleDays.value.filter(day => day.items.length > 0).length)
const hasCancelableChanges = computed(() => dirtyKeys.value.length > 0 || scheduleDays.value.some((schedule) => {
  const key = periodKey(schedule.saleDayKey, schedule.mealPeriod)
  const persisted = persistedSchedules.value.find(item => periodKey(item.saleDayKey, item.mealPeriod) === key)
  return !persisted || !schedulesMatch(schedule, persisted)
}))
const editingSchedule = computed(() => editing.value ? scheduleByKey.value.get(periodKey(editing.value.saleDayKey, editing.value.mealPeriod)) : undefined)
const editingMealLabel = computed(() => editing.value ? mealLabels.find(meal => meal.key === editing.value?.mealPeriod)?.label ?? '' : '')
const availableDishes = computed(() => {
  if (!editing.value) return []
  const selectedIds = new Set(editingSchedule.value?.items.map(item => item.product.id) ?? [])
  return productCatalog.value.filter(product => !selectedIds.has(product.id))
})

function isDirty(day: MenuScheduleDay) {
  return dirtyKeys.value.includes(periodKey(day.saleDayKey, day.mealPeriod))
}

function schedulesMatch(left: MenuScheduleDay, right: MenuScheduleDay) {
  return left.status === right.status
    && left.items.length === right.items.length
    && left.items.every((item, index) => item.product.id === right.items[index]?.product.id)
}

function markDirty(day: MenuScheduleDay) {
  const key = periodKey(day.saleDayKey, day.mealPeriod)
  if (!dirtyKeys.value.includes(key)) dirtyKeys.value = [...dirtyKeys.value, key]
}

function replaceSchedule(next: MenuScheduleDay) {
  const key = periodKey(next.saleDayKey, next.mealPeriod)
  const index = scheduleDays.value.findIndex(day => periodKey(day.saleDayKey, day.mealPeriod) === key)
  if (index < 0) scheduleDays.value = [...scheduleDays.value, next]
  else scheduleDays.value[index] = next
}

function copySchedule(schedule: MenuScheduleDay): MenuScheduleDay {
  return { ...schedule, items: schedule.items.map(item => ({ ...item, product: { ...item.product } })) }
}

function setPersistedSchedules(schedules: MenuScheduleDay[]) {
  persistedSchedules.value = schedules.map(copySchedule)
}

function setPersistedSchedule(schedule: MenuScheduleDay) {
  const key = periodKey(schedule.saleDayKey, schedule.mealPeriod)
  const index = persistedSchedules.value.findIndex(item => periodKey(item.saleDayKey, item.mealPeriod) === key)
  if (index < 0) persistedSchedules.value = [...persistedSchedules.value, copySchedule(schedule)]
  else persistedSchedules.value[index] = copySchedule(schedule)
}

function productOptionLabel(product: Product) {
  const state = !product.active ? '已下架' : product.stock <= 0 ? '库存为 0' : ''
  return `${product.name}　库存 ${product.stock} 份　¥${product.price.toFixed(2)}${state ? `　${state}` : ''}`
}

function productFallbackIcon(product: Product) {
  if (product.category === '热菜') return '🍲'
  if (product.category === '素菜') return '🥦'
  return '🍵'
}

function productDisplayImage(product: Product) {
  return product.imageUrl || productTypes.value.find(type => type.name === product.category)?.imageUrl || null
}

function productWarning(product: Product) {
  if (!product.active) return '已下架'
  if (product.stock <= 0) return '库存为 0'
  return ''
}

async function loadProducts() {
  const firstPage = await productApi.list({ page: 1, pageSize: 100 })
  const results = [...firstPage.data]
  for (let page = 2; page <= firstPage.meta.totalPages; page++) {
    const next = await productApi.list({ page, pageSize: 100 })
    results.push(...next.data)
  }
  productCatalog.value = results
}

async function loadPage() {
  loading.value = true
  loadError.value = ''
  try {
    const configuration: SystemConfiguration = await systemConfigurationApi.get()
    saleMode.value = configuration.menuSaleMode
    weeklySaleDays.value = configuration.weeklySaleDays?.length ? configuration.weeklySaleDays : [1, 2, 3, 4, 5, 6, 7]
    monthlySaleDays.value = configuration.monthlySaleDays?.length ? configuration.monthlySaleDays : Array.from({ length: 31 }, (_, index) => index + 1)
    mealPeriods.value = configuration.mealPeriods
    const [menuResult] = await Promise.all([menuApi.list(saleMode.value), loadProducts(), productTypeApi.list().then((types) => { productTypes.value = types })])
    scheduleDays.value = menuResult.days
    setPersistedSchedules(menuResult.days)
    dirtyKeys.value = []
    selectedRemovalIds.value = {}
  } catch (error) {
    loadError.value = error instanceof Error ? error.message : '菜单数据加载失败。'
  } finally {
    loading.value = false
  }
}

onMounted(() => { void loadPage() })

function openEdit(saleDayKey: string, mealPeriod: MealPeriod) {
  editing.value = { saleDayKey, mealPeriod }
  choice.value = []
}

function addDishes() {
  if (!editing.value || !choice.value.length) return
  const schedule = editingSchedule.value
  if (!schedule) return
  const selectedProducts = choice.value.map(id => productCatalog.value.find(product => product.id === id)).filter((product): product is Product => product !== undefined)
  replaceSchedule({ ...schedule, items: [...schedule.items, ...selectedProducts.map((product, index) => ({ sortOrder: schedule.items.length + index, product }))] })
  markDirty(schedule)
  editing.value = null
}

function selectedDishIds(schedule?: MenuScheduleDay) {
  if (!schedule) return []
  return selectedRemovalIds.value[periodKey(schedule.saleDayKey, schedule.mealPeriod)] ?? []
}

function setSelectedDishIds(schedule: MenuScheduleDay | undefined, value: unknown) {
  if (!schedule) return
  const key = periodKey(schedule.saleDayKey, schedule.mealPeriod)
  selectedRemovalIds.value = {
    ...selectedRemovalIds.value,
    [key]: Array.isArray(value) ? value.map(Number) : [],
  }
}

async function removeDish(schedule: MenuScheduleDay, productId: number) {
  const product = schedule.items.find(item => item.product.id === productId)?.product
  if (!product) return
  try {
    await ElMessageBox.confirm(`确认从该餐次菜单移除“${product.name}”吗？`, '确认移除菜品', {
      type: 'warning',
      confirmButtonText: '移除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  replaceSchedule({ ...schedule, items: schedule.items.filter(item => item.product.id !== productId).map((item, index) => ({ ...item, sortOrder: index })) })
  setSelectedDishIds(schedule, selectedDishIds(schedule).filter(id => id !== productId))
  markDirty(schedule)
}

async function removeSelectedDishes(schedule?: MenuScheduleDay) {
  if (!schedule) return
  const ids = selectedDishIds(schedule)
  if (!ids.length) return
  try {
    await ElMessageBox.confirm(`确认从该餐次菜单移除选中的 ${ids.length} 道菜吗？`, '确认批量移除', {
      type: 'warning',
      confirmButtonText: '批量移除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  const selected = new Set(ids)
  replaceSchedule({ ...schedule, items: schedule.items.filter(item => !selected.has(item.product.id)).map((item, index) => ({ ...item, sortOrder: index })) })
  setSelectedDishIds(schedule, [])
  markDirty(schedule)
}

async function cancelAllChanges() {
  if (!hasCancelableChanges.value) return
  cancelingAll.value = true
  try {
    for (const schedule of [...scheduleDays.value]) {
      const key = periodKey(schedule.saleDayKey, schedule.mealPeriod)
      const persisted = persistedSchedules.value.find(item => periodKey(item.saleDayKey, item.mealPeriod) === key)
      if (persisted && schedulesMatch(schedule, persisted)) {
        replaceSchedule(copySchedule(persisted))
        dirtyKeys.value = dirtyKeys.value.filter(value => value !== key)
        setSelectedDishIds(schedule, [])
        continue
      }

      let restored = await menuApi.saveDraft(saleMode.value, schedule.saleDayKey, schedule.mealPeriod, persisted?.items.map(item => item.product.id) ?? [])
      if (persisted?.status === 'PUBLISHED' && persisted.items.length > 0) {
        restored = await menuApi.publish(saleMode.value, schedule.saleDayKey, schedule.mealPeriod)
      }
      replaceSchedule(restored)
      setPersistedSchedule(restored)
      dirtyKeys.value = dirtyKeys.value.filter(value => value !== key)
      setSelectedDishIds(schedule, [])
    }
    ElMessage.success('未发布的更改已取消，菜单恢复到之前的数据。')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '取消更改失败。')
  } finally {
    cancelingAll.value = false
  }
}

async function saveSchedule(schedule: MenuScheduleDay, showMessage = true) {
  const key = periodKey(schedule.saleDayKey, schedule.mealPeriod)
  savingKey.value = key
  try {
    const saved = await menuApi.saveDraft(saleMode.value, schedule.saleDayKey, schedule.mealPeriod, schedule.items.map(item => item.product.id))
    replaceSchedule(saved)
    dirtyKeys.value = dirtyKeys.value.filter(value => value !== key)
    if (showMessage) ElMessage.success('餐次菜单草稿已保存。')
    return true
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '菜单草稿保存失败。')
    return false
  } finally {
    savingKey.value = ''
  }
}

async function saveDirtySchedules() {
  const keys = [...dirtyKeys.value]
  let savedCount = 0
  for (const key of keys) {
    const schedule = scheduleDays.value.find(day => periodKey(day.saleDayKey, day.mealPeriod) === key)
    if (schedule && await saveSchedule(schedule, false)) savedCount++
  }
  return { total: keys.length, savedCount }
}

async function saveAll() {
  const result = await saveDirtySchedules()
  if (!result.total) {
    ElMessage.info('当前没有未保存的菜单修改。')
    return
  }
  const { total, savedCount } = result
  if (savedCount === total) ElMessage.success(`已保存 ${savedCount} 个餐次菜单草稿。`)
  else ElMessage.warning(`已保存 ${savedCount}/${total} 个餐次菜单，请检查未保存项。`)
}

async function publishAllSchedules() {
  if (!publishableCount.value) {
    ElMessage.warning('当前没有已安排菜品的餐次菜单可发布。')
    return
  }
  publishingAll.value = true
  try {
    const saveResult = await saveDirtySchedules()
    if (saveResult.savedCount !== saveResult.total) return
    const result = await menuApi.publishAll(saleMode.value)
    scheduleDays.value = result.days
    setPersistedSchedules(result.days)
    dirtyKeys.value = []
    const count = result.days.filter(day => day.status === 'PUBLISHED' && day.items.length > 0).length
    ElMessage.success(`已发布 ${count} 个餐次菜单。`)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '全部发布失败。')
  } finally {
    publishingAll.value = false
  }
}

async function publishSchedule(day: DayView, meal: MealView) {
  if (!meal.schedule?.items.length) {
    ElMessage.warning('请先为该餐次安排至少一道菜。')
    return
  }
  const key = periodKey(day.saleDayKey, meal.key)
  publishingKey.value = key
  try {
    let current = meal.schedule
    if (isDirty(current)) {
      const saved = await menuApi.saveDraft(saleMode.value, day.saleDayKey, meal.key, current.items.map(item => item.product.id))
      replaceSchedule(saved)
      setPersistedSchedule(saved)
      dirtyKeys.value = dirtyKeys.value.filter(value => value !== key)
      current = saved
    }
    const published = await menuApi.publish(saleMode.value, day.saleDayKey, meal.key)
    replaceSchedule(published)
    setPersistedSchedule(published)
    ElMessage.success(`${day.label}${meal.label}菜单已发布。`)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '菜单发布失败。')
  } finally {
    publishingKey.value = ''
  }
}
</script>

<template>
  <div>
    <div class="page-heading">
      <div><h2>{{ saleMode === 'WEEKLY' ? '每周菜单' : '月度日期菜单' }}</h2><p>先配置餐次售卖时间，再分别为每一天、每个餐次安排菜品。可从菜品管理中选择任意菜品。</p></div>
      <div class="heading-actions"><el-tag :type="dirtyKeys.length ? 'warning' : 'success'">{{ dirtyKeys.length ? `${dirtyKeys.length} 项待保存` : `已发布 ${publishedCount} / ${scheduleCount} 个餐次` }}</el-tag><el-button :loading="cancelingAll" :disabled="!hasCancelableChanges || loading || publishingAll || Boolean(savingKey)" @click="cancelAllChanges">取消更改</el-button><el-button :loading="Boolean(savingKey)" :disabled="!dirtyKeys.length || publishingAll || cancelingAll" @click="saveAll">保存草稿</el-button><el-button type="primary" :loading="publishingAll" :disabled="loading || !publishableCount || cancelingAll" @click="publishAllSchedules">全部发布</el-button></div>
    </div>

    <section class="panel week-summary">
      <div><span class="week-title">{{ scheduleTitle }}</span><span class="week-range">{{ scheduleRange }}</span><span class="week-hint">{{ mealOptions.map(meal => meal.label).join('、') || '尚未启用餐次' }} · 每餐次可添加多个菜品</span></div>
      <label class="date-field"><span>{{ saleMode === 'WEEKLY' ? '选择周次' : '选择月份' }}</span><el-date-picker v-if="saleMode === 'WEEKLY'" v-model="week" type="week" format="YYYY年第ww周" value-format="YYYY-MM-DD" /><el-date-picker v-else v-model="month" type="month" format="YYYY年MM月" value-format="YYYY-MM" /></label>
    </section>

    <el-alert v-if="loadError" :title="loadError" type="error" :closable="false" show-icon class="load-error"><template #default><el-button link type="primary" @click="loadPage">重新加载</el-button></template></el-alert>
    <el-alert v-else-if="!loading && !mealOptions.length" title="当前没有启用的售卖餐次，请先在点餐设置中配置时间段。" type="warning" :closable="false" show-icon class="load-error" />

    <div v-loading="loading" class="week-grid">
      <section v-for="day in displayDays" :key="day.key" class="day-card panel" :class="{ today: day.isToday, unavailable: !day.exists }">
        <div class="day-head"><div><strong>{{ day.label }}</strong><span>{{ day.date }}</span></div><el-tag v-if="day.isToday" size="small" type="warning">今天</el-tag></div>
        <section v-for="meal in day.meals" :key="meal.key" class="meal-card">
          <header class="meal-head">
            <div><strong>{{ meal.label }}</strong><span>{{ meal.timeLabel }}</span></div>
            <el-tag v-if="meal.schedule && isDirty(meal.schedule)" size="small" type="warning">未保存</el-tag>
            <el-tag v-else-if="meal.schedule?.status === 'PUBLISHED'" size="small" type="success">已发布</el-tag>
            <el-tag v-else size="small" type="info">草稿</el-tag>
          </header>
          <el-checkbox-group :model-value="selectedDishIds(meal.schedule)" class="dish-list" @update:model-value="setSelectedDishIds(meal.schedule, $event)">
            <div v-for="item in meal.schedule?.items ?? []" :key="item.product.id" class="dish-row">
              <div class="dish-main">
                <el-checkbox :value="item.product.id" :aria-label="`选择${item.product.name}`" />
                <el-image v-if="productDisplayImage(item.product)" class="dish-thumb" :src="productDisplayImage(item.product) || ''" :preview-src-list="[productDisplayImage(item.product) || '']" preview-teleported fit="cover">
                  <template #error><span class="dish-thumb-placeholder">{{ productFallbackIcon(item.product) }}</span></template>
                </el-image>
                <span v-else class="dish-thumb-placeholder">{{ productFallbackIcon(item.product) }}</span>
                <div class="dish-name" :title="item.product.name">{{ item.product.name }}</div>
                <span class="dish-summary">¥{{ item.product.price.toFixed(2) }} · 库存 {{ item.product.stock }}</span>
              </div>
              <div class="dish-actions">
                <el-tag v-if="productWarning(item.product)" size="small" type="danger">{{ productWarning(item.product) }}</el-tag>
                <el-button class="remove-dish" link type="danger" aria-label="移除菜品" @click="meal.schedule && removeDish(meal.schedule, item.product.id)">移除</el-button>
              </div>
            </div>
            <div v-if="!meal.schedule?.items.length" class="no-dish">还未安排菜品</div>
          </el-checkbox-group>
          <div class="meal-actions">
            <el-button plain :disabled="!day.exists" @click="openEdit(day.saleDayKey, meal.key)">＋ 添加菜品</el-button>
            <el-button plain type="danger" :disabled="!selectedDishIds(meal.schedule).length" @click="removeSelectedDishes(meal.schedule)">批量移除</el-button>
            <span class="action-spacer" />
            <el-button :disabled="!meal.schedule || !isDirty(meal.schedule)" :loading="savingKey === periodKey(day.saleDayKey, meal.key)" @click="meal.schedule && saveSchedule(meal.schedule)">保存</el-button>
            <el-button type="primary" :disabled="!day.exists || !meal.schedule?.items.length" :loading="publishingKey === periodKey(day.saleDayKey, meal.key)" @click="publishSchedule(day, meal)">{{ meal.schedule?.status === 'PUBLISHED' && !isDirty(meal.schedule) ? '更新发布' : '发布' }}</el-button>
          </div>
        </section>
        <div v-if="!day.meals.length" class="no-meals">当前没有启用餐次</div>
      </section>
    </div>

    <section class="panel menu-note"><div class="note-badge" aria-hidden="true">i</div><div><strong>菜品选择</strong><p>下架或库存为 0 的菜品也可以发布；小程序会展示这些菜品并标记为暂不可点。</p></div></section>

    <el-dialog :model-value="Boolean(editing)" :title="editing ? `添加${editingMealLabel}菜品` : ''" width="500px" @close="editing = null" @closed="choice = []">
      <el-form label-position="top"><el-form-item label="选择菜品（可多选）"><el-select v-model="choice" multiple collapse-tags collapse-tags-tooltip filterable placeholder="可搜索并多选全部菜品" style="width: 100%"><el-option v-for="product in availableDishes" :key="product.id" :label="productOptionLabel(product)" :value="product.id" /></el-select></el-form-item></el-form>
      <el-empty v-if="!availableDishes.length" :image-size="64" description="菜品管理中暂无可选菜品" />
      <template #footer><el-button @click="editing = null">取消</el-button><el-button type="primary" :disabled="!choice.length" @click="addDishes">添加 {{ choice.length || '' }} 道菜</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.heading-actions{display:flex;align-items:center;gap:9px}.week-summary{display:flex;align-items:center;justify-content:space-between;margin-bottom:17px;padding:18px 20px}.week-title{font-size:14px;font-weight:650}.week-range{margin-left:13px;color:#776359;font-size:11px}.week-hint{display:block;margin-top:5px;color:#776359;font-size:11px}.date-field{display:flex;align-items:center;gap:10px;color:#776359;font-size:12px}.week-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px;min-height:100px}.day-card{display:flex;min-height:250px;flex-direction:column;padding:16px}.day-card.today{border-color:#d5a387;box-shadow:0 0 0 2px #fff2e4}.day-card.unavailable{background:#f8f5f1}.day-head{display:flex;align-items:center;gap:8px;min-height:34px;padding-bottom:12px;border-bottom:1px solid #eee5dd}.day-head>div{min-width:0}.day-head strong{font-size:14px}.day-head span{margin-left:8px;color:#75665a;font-size:11px}.meal-card{margin-top:12px;padding:11px;border:1px solid #eee5dd;border-radius:8px;background:#fffdfb}.meal-head{display:flex;align-items:center;justify-content:space-between;gap:8px;padding-bottom:8px;border-bottom:1px solid #f2eae3}.meal-head>div{display:flex;align-items:center;gap:8px}.meal-head strong{color:#514239;font-size:12px}.meal-head span{color:#6e5e52;font-size:11px}.dish-list{display:block;min-height:42px;padding-top:3px}.dish-list :deep(.el-checkbox){margin-right:0}.dish-row{display:flex;align-items:center;justify-content:space-between;gap:8px;padding:7px 0;color:#514239;font-size:12px}.dish-main{display:flex;min-width:0;flex:1;align-items:center;gap:6px}.dish-thumb{display:block;width:34px;height:34px;flex:none;overflow:hidden;border-radius:7px;background:#fff2e4}.dish-thumb-placeholder{display:grid;width:34px;height:34px;flex:none;place-items:center;border-radius:7px;background:#fff2e4;font-size:16px}.dish-name{display:block;min-width:4em;min-height:1.4em;flex:1;overflow:hidden;color:#514239;font-size:12px;line-height:1.4;text-overflow:ellipsis;white-space:nowrap}.dish-summary{flex:none;white-space:nowrap;color:#76675b;font-size:10px}.dish-actions{display:flex;flex:none;align-items:center;gap:6px}.remove-dish{flex:none;padding:6px}.no-dish,.no-meals{padding:16px 3px;color:#72665c;text-align:center;font-size:11px}.meal-actions{display:flex;align-items:center;gap:6px;margin-top:6px}.meal-actions .el-button{min-height:30px;padding:7px 9px}.action-spacer{flex:1}.menu-note{display:flex;gap:11px;margin-top:16px;padding:15px}.note-badge{display:grid;width:24px;height:24px;flex:none;place-items:center;border-radius:50%;background:#fff2e4;color:#8a432b;font-size:12px}.menu-note strong{font-size:12px}.menu-note p{margin:4px 0 0;color:#776359;font-size:11px;line-height:1.6}.load-error{margin-bottom:14px}
@media(max-width:980px){.week-grid{grid-template-columns:1fr}}
@media(max-width:640px){.heading-actions{align-items:flex-end;flex-direction:column}.week-summary{align-items:flex-start;gap:14px;flex-direction:column}.date-field{align-items:flex-start;flex-direction:column;gap:6px}.week-grid{grid-template-columns:minmax(0,1fr)}.day-card{min-height:220px}.meal-actions{flex-wrap:wrap}.meal-actions .action-spacer{display:none}.meal-actions .el-button:first-child{margin-right:auto}}
</style>
