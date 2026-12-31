<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { productApi, productTypeApi, systemConfigurationApi, type MealPeriod, type MealTimeRange, type ProductTypeSetting, type ReservationServiceId, type ReservationServiceSettings, type ReservationSettingsByService, type ReservationTimeRange, type ReservationTimeRangesByService, type SystemConfiguration } from '@/api'

interface ServiceSettings {
  lowStockAlert: boolean
  orderMessage: boolean
}

const localSettingsKey = 'yue-admin-service-settings'
const reservationServices: { id: ReservationServiceId; label: string }[] = [
  { id: 'haircut', label: '理发预约' },
  { id: 'wash', label: '洗车预约' },
]
const reservationServiceIds: ReservationServiceId[] = reservationServices.map(service => service.id)
const activeReservationService = ref<ReservationServiceId>('haircut')

function defaultReservationServiceSettings(): ReservationServiceSettings {
  return { dateMode: 'SINGLE_DATE', dayCount: 7, availabilityBoundary: 'END_BEFORE', availabilityMinutes: 0, autoComplete: false, restDayMode: 'WEEKLY', weeklyRestDays: [], monthlyRestDays: [] }
}

function defaultReservationTimeRanges(): ReservationTimeRange[] {
  return [
    { startTime: '08:00', endTime: '12:00', capacity: 12 },
    { startTime: '13:00', endTime: '18:00', capacity: 12 },
  ]
}

const initialSettings: ServiceSettings = {
  lowStockAlert: true,
  orderMessage: true,
}
const settings = reactive<ServiceSettings>({ ...initialSettings })
const savedSettings = ref<ServiceSettings>({ ...initialSettings })
const configuration = reactive<SystemConfiguration>({
  menuSaleMode: 'WEEKLY',
  weeklySaleDays: [1, 2, 3, 4, 5, 6, 7],
  monthlySaleDays: Array.from({ length: 31 }, (_, index) => index + 1),
  reservationDateMode: 'SINGLE_DATE',
  reservationTimeRanges: defaultReservationTimeRanges(),
  reservationTimeRangesByService: {
    haircut: defaultReservationTimeRanges(),
    wash: defaultReservationTimeRanges(),
  },
  reservationSettingsByService: {
    haircut: defaultReservationServiceSettings(),
    wash: defaultReservationServiceSettings(),
  },
  reservationOpen: true,
  reservationDayCount: 7,
  reservationAvailabilityBoundary: 'END_BEFORE',
  reservationAvailabilityMinutes: 0,
  reservationAutoComplete: false,
  mealPeriods: defaultMealPeriods(),
  onlineOrderingEnabled: true,
  orderCancellationMode: 'ANYTIME',
  orderCancellationWindowMinutes: 15,
  perUserProductLimit: 1,
  perOrderProductLimit: 1,
})
const savedConfiguration = ref<SystemConfiguration | null>(null)
const productTypes = ref<ProductTypeSetting[]>([
  { name: '热菜', imageUrl: null, sortOrder: 0 },
  { name: '素菜', imageUrl: null, sortOrder: 1 },
  { name: '汤品', imageUrl: null, sortOrder: 2 },
])
const newProductTypeName = ref('')
const addingProductType = ref(false)
const uploadingTypeName = ref('')
const productTypeError = ref('')
const typeImageInputs = new Map<string, HTMLInputElement>()
const loading = ref(true)
const saving = ref(false)
const activeTab = ref<'ordering' | 'reservation'>('ordering')
const orderingSettingSupported = ref(false)
const reservationServiceConfigSupported = ref(false)
const errorMessage = ref('')
const weekDays = [
  { value: 1, label: '周一' }, { value: 2, label: '周二' }, { value: 3, label: '周三' },
  { value: 4, label: '周四' }, { value: 5, label: '周五' }, { value: 6, label: '周六' },
  { value: 7, label: '周日' },
]
const monthDays = Array.from({ length: 31 }, (_, index) => index + 1)
const restWeekDays = [
  { value: 1, label: '周一' }, { value: 2, label: '周二' }, { value: 3, label: '周三' },
  { value: 4, label: '周四' }, { value: 5, label: '周五' }, { value: 6, label: '周六' },
  { value: 7, label: '周日' },
]
const mealOptions: { key: MealPeriod; label: string }[] = [
  { key: 'BREAKFAST', label: '早餐' },
  { key: 'LUNCH', label: '中餐' },
  { key: 'DINNER', label: '晚餐' },
  { key: 'LATE_NIGHT', label: '夜宵' },
]

function defaultMealPeriods(): Record<MealPeriod, MealTimeRange | null> {
  return {
    BREAKFAST: null,
    LUNCH: { startTime: '11:00:00', endTime: '14:00:00' },
    DINNER: { startTime: '17:00:00', endTime: '20:00:00' },
    LATE_NIGHT: null,
  }
}

function cloneMealPeriods(value?: Record<MealPeriod, MealTimeRange | null>): Record<MealPeriod, MealTimeRange | null> {
  const source = value ?? defaultMealPeriods()
  return {
    BREAKFAST: source.BREAKFAST ? { ...source.BREAKFAST } : null,
    LUNCH: source.LUNCH ? { ...source.LUNCH } : null,
    DINNER: source.DINNER ? { ...source.DINNER } : null,
    LATE_NIGHT: source.LATE_NIGHT ? { ...source.LATE_NIGHT } : null,
  }
}

function cloneConfiguration(value: SystemConfiguration): SystemConfiguration {
  const rangesByService = cloneReservationTimeRangesByService(value.reservationTimeRangesByService)
  const settingsByService = cloneReservationSettingsByService(value.reservationSettingsByService)
  return { ...value, weeklySaleDays: [...value.weeklySaleDays], monthlySaleDays: [...value.monthlySaleDays], reservationDateMode: settingsByService.haircut.dateMode, reservationTimeRanges: rangesByService.haircut.map(range => ({ ...range })), reservationTimeRangesByService: rangesByService, reservationSettingsByService: settingsByService, reservationDayCount: settingsByService.haircut.dayCount, reservationAvailabilityBoundary: settingsByService.haircut.availabilityBoundary, reservationAvailabilityMinutes: settingsByService.haircut.availabilityMinutes, reservationAutoComplete: settingsByService.haircut.autoComplete, mealPeriods: cloneMealPeriods(value.mealPeriods) }
}

function normalizeReservationTimeRangeList(ranges?: ReservationTimeRange[]): ReservationTimeRange[] {
  return ranges?.length
    ? ranges.map(range => ({ startTime: range.startTime.slice(0, 5), endTime: range.endTime.slice(0, 5), capacity: Number.isInteger(range.capacity) && range.capacity >= 1 && range.capacity <= 999 ? range.capacity : 12 }))
    : defaultReservationTimeRanges()
}

function normalizeReservationTimeRangesByService(value: SystemConfiguration): ReservationTimeRangesByService {
  const fallback = normalizeReservationTimeRangeList(value.reservationTimeRanges)
  return {
    haircut: normalizeReservationTimeRangeList(value.reservationTimeRangesByService?.haircut ?? fallback),
    wash: normalizeReservationTimeRangeList(value.reservationTimeRangesByService?.wash ?? fallback),
  }
}

function cloneReservationTimeRangesByService(value: ReservationTimeRangesByService): ReservationTimeRangesByService {
  return {
    haircut: value.haircut.map(range => ({ ...range })),
    wash: value.wash.map(range => ({ ...range })),
  }
}

function normalizeReservationSettingsByService(value: SystemConfiguration): ReservationSettingsByService {
  const legacy: ReservationServiceSettings = {
    dateMode: value.reservationDateMode === 'MULTIPLE_DATES' ? 'MULTIPLE_DATES' : 'SINGLE_DATE',
    dayCount: Number.isInteger(value.reservationDayCount) && value.reservationDayCount >= 1 && value.reservationDayCount <= 31 ? value.reservationDayCount : 7,
    availabilityBoundary: value.reservationAvailabilityBoundary === 'START_AFTER' ? 'START_AFTER' : 'END_BEFORE',
    availabilityMinutes: Number.isInteger(value.reservationAvailabilityMinutes) && value.reservationAvailabilityMinutes >= 0 && value.reservationAvailabilityMinutes <= 999 ? value.reservationAvailabilityMinutes : 0,
    autoComplete: value.reservationAutoComplete ?? false,
    restDayMode: 'WEEKLY',
    weeklyRestDays: [],
    monthlyRestDays: [],
  }
  const normalize = (settings?: ReservationServiceSettings): ReservationServiceSettings => ({
    dateMode: settings?.dateMode === 'MULTIPLE_DATES' ? 'MULTIPLE_DATES' : settings?.dateMode === 'SINGLE_DATE' ? 'SINGLE_DATE' : legacy.dateMode,
    dayCount: Number.isInteger(settings?.dayCount) && settings!.dayCount >= 1 && settings!.dayCount <= 31 ? settings!.dayCount : legacy.dayCount,
    availabilityBoundary: settings?.availabilityBoundary === 'START_AFTER' ? 'START_AFTER' : settings?.availabilityBoundary === 'END_BEFORE' ? 'END_BEFORE' : legacy.availabilityBoundary,
    availabilityMinutes: Number.isInteger(settings?.availabilityMinutes) && settings!.availabilityMinutes >= 0 && settings!.availabilityMinutes <= 999 ? settings!.availabilityMinutes : legacy.availabilityMinutes,
    autoComplete: typeof settings?.autoComplete === 'boolean' ? settings.autoComplete : legacy.autoComplete,
    restDayMode: settings?.restDayMode === 'MONTHLY_DATE' ? 'MONTHLY_DATE' : 'WEEKLY',
    weeklyRestDays: [...new Set((settings?.weeklyRestDays ?? []).filter(day => Number.isInteger(day) && day >= 1 && day <= 7))].sort((a, b) => a - b),
    monthlyRestDays: [...new Set((settings?.monthlyRestDays ?? []).filter(day => Number.isInteger(day) && day >= 1 && day <= 31))].sort((a, b) => a - b),
  })
  return { haircut: normalize(value.reservationSettingsByService?.haircut), wash: normalize(value.reservationSettingsByService?.wash) }
}

function cloneReservationSettingsByService(value: ReservationSettingsByService): ReservationSettingsByService {
  return {
    haircut: { ...value.haircut, weeklyRestDays: [...value.haircut.weeklyRestDays], monthlyRestDays: [...value.haircut.monthlyRestDays] },
    wash: { ...value.wash, weeklyRestDays: [...value.wash.weeklyRestDays], monthlyRestDays: [...value.wash.monthlyRestDays] },
  }
}

function normalizeConfiguration(value: SystemConfiguration): SystemConfiguration {
  const settingsByService = normalizeReservationSettingsByService(value)
  return {
    ...value,
    weeklySaleDays: value.weeklySaleDays?.length ? [...value.weeklySaleDays] : weekDays.map(day => day.value),
    monthlySaleDays: value.monthlySaleDays?.length ? [...value.monthlySaleDays] : [...monthDays],
    reservationTimeRanges: normalizeReservationTimeRangesByService(value).haircut,
    reservationTimeRangesByService: normalizeReservationTimeRangesByService(value),
    reservationSettingsByService: settingsByService,
    reservationDateMode: settingsByService.haircut.dateMode,
    reservationOpen: value.reservationOpen ?? true,
    reservationDayCount: settingsByService.haircut.dayCount,
    reservationAvailabilityBoundary: settingsByService.haircut.availabilityBoundary,
    reservationAvailabilityMinutes: settingsByService.haircut.availabilityMinutes,
    reservationAutoComplete: settingsByService.haircut.autoComplete,
    mealPeriods: cloneMealPeriods(value.mealPeriods),
    onlineOrderingEnabled: value.onlineOrderingEnabled ?? true,
    orderCancellationMode: value.orderCancellationMode ?? 'ANYTIME',
    orderCancellationWindowMinutes: value.orderCancellationWindowMinutes >= 1 && value.orderCancellationWindowMinutes <= 1440 ? value.orderCancellationWindowMinutes : 15,
    perUserProductLimit: Number.isInteger(value.perUserProductLimit) && value.perUserProductLimit >= 1 && value.perUserProductLimit <= 100 ? value.perUserProductLimit : 1,
    perOrderProductLimit: Number.isInteger(value.perOrderProductLimit) && value.perOrderProductLimit >= 1 && value.perOrderProductLimit <= 100 ? value.perOrderProductLimit : 1,
  }
}

function sameMealPeriods(left: Record<MealPeriod, MealTimeRange | null>, right: Record<MealPeriod, MealTimeRange | null>) {
  return mealOptions.every(({ key }) => {
    const a = left[key]
    const b = right[key]
    return a === null ? b === null : b !== null && a.startTime === b.startTime && a.endTime === b.endTime
  })
}

function sameDays(left: number[], right: number[]) {
  const a = [...left].sort((x, y) => x - y)
  const b = [...right].sort((x, y) => x - y)
  return a.length === b.length && a.every((day, index) => day === b[index])
}

function sameReservationTimeRangeLists(left: ReservationTimeRange[], right: ReservationTimeRange[]) {
  const sortRanges = (ranges: ReservationTimeRange[]) => ranges
    .map(range => ({ startTime: range.startTime.slice(0, 5), endTime: range.endTime.slice(0, 5), capacity: range.capacity }))
    .sort((a, b) => a.startTime.localeCompare(b.startTime))
  const sortedLeft = sortRanges(left)
  const sortedRight = sortRanges(right)
  return sortedLeft.length === sortedRight.length && sortedLeft.every((range, index) =>
    range.startTime === sortedRight[index].startTime && range.endTime === sortedRight[index].endTime && range.capacity === sortedRight[index].capacity)
}

function sameReservationTimeRangesByService(left: ReservationTimeRangesByService, right: ReservationTimeRangesByService) {
  return reservationServiceIds.every(serviceId => sameReservationTimeRangeLists(left[serviceId], right[serviceId]))
}

function sameReservationSettingsByService(left: ReservationSettingsByService, right: ReservationSettingsByService) {
  return reservationServiceIds.every(serviceId => {
    const a = left[serviceId]
    const b = right[serviceId]
    return a.dateMode === b.dateMode
      && a.dayCount === b.dayCount
      && a.availabilityBoundary === b.availabilityBoundary
      && a.availabilityMinutes === b.availabilityMinutes
      && a.autoComplete === b.autoComplete
      && a.restDayMode === b.restDayMode
      && sameDays(a.weeklyRestDays, b.weeklyRestDays)
      && sameDays(a.monthlyRestDays, b.monthlyRestDays)
  })
}

const configurationChanged = computed(() => savedConfiguration.value !== null && (
  configuration.menuSaleMode !== savedConfiguration.value.menuSaleMode
  || !sameDays(configuration.weeklySaleDays, savedConfiguration.value.weeklySaleDays)
  || !sameDays(configuration.monthlySaleDays, savedConfiguration.value.monthlySaleDays)
  || !sameReservationTimeRangesByService(configuration.reservationTimeRangesByService, savedConfiguration.value.reservationTimeRangesByService)
  || !sameReservationSettingsByService(configuration.reservationSettingsByService, savedConfiguration.value.reservationSettingsByService)
  || configuration.reservationOpen !== savedConfiguration.value.reservationOpen
  || configuration.onlineOrderingEnabled !== savedConfiguration.value.onlineOrderingEnabled
  || configuration.orderCancellationMode !== savedConfiguration.value.orderCancellationMode
  || configuration.orderCancellationWindowMinutes !== savedConfiguration.value.orderCancellationWindowMinutes
  || configuration.perUserProductLimit !== savedConfiguration.value.perUserProductLimit
  || configuration.perOrderProductLimit !== savedConfiguration.value.perOrderProductLimit
  || !sameMealPeriods(configuration.mealPeriods, savedConfiguration.value.mealPeriods)
))
const settingsChanged = computed(() => Object.keys(settings).some(key => {
  const settingKey = key as keyof ServiceSettings
  return settings[settingKey] !== savedSettings.value[settingKey]
}))
const hasChanges = computed(() => configurationChanged.value || settingsChanged.value)

function mealTimeValue(key: MealPeriod) {
  const range = configuration.mealPeriods[key]
  return range ? [range.startTime, range.endTime] : null
}

function setMealTime(key: MealPeriod, value: unknown) {
  if (!Array.isArray(value) || value.length !== 2 || !value[0] || !value[1]) {
    configuration.mealPeriods[key] = null
    return
  }
  configuration.mealPeriods[key] = { startTime: String(value[0]), endTime: String(value[1]) }
}

function reservationTimeRangeValue(serviceId: ReservationServiceId, index: number) {
  const range = configuration.reservationTimeRangesByService[serviceId][index]
  return range ? [range.startTime, range.endTime] : null
}

function setReservationTimeRange(serviceId: ReservationServiceId, index: number, value: unknown) {
  if (!Array.isArray(value) || value.length !== 2 || !value[0] || !value[1]) return
  configuration.reservationTimeRangesByService[serviceId][index] = {
    startTime: String(value[0]).slice(0, 5),
    endTime: String(value[1]).slice(0, 5),
    capacity: configuration.reservationTimeRangesByService[serviceId][index].capacity,
  }
}

function addReservationTimeRange(serviceId: ReservationServiceId) {
  const minutesFor = (value: string) => {
    const [hour, minute] = value.slice(0, 5).split(':').map(Number)
    return hour * 60 + minute
  }
  const ranges = configuration.reservationTimeRangesByService[serviceId]
  const startMinutes = ranges.length
    ? Math.max(...ranges.map(range => minutesFor(range.endTime)))
    : 8 * 60
  const endMinutes = startMinutes + 60
  if (endMinutes >= 24 * 60) {
    ElMessage.warning('当天已没有可自动添加的一小时时段，请手动调整现有区间。')
    return
  }
  const format = (minutes: number) => `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
  ranges.push({ startTime: format(startMinutes), endTime: format(endMinutes), capacity: 12 })
}

function removeReservationTimeRange(serviceId: ReservationServiceId, index: number) {
  configuration.reservationTimeRangesByService[serviceId].splice(index, 1)
}

function loadLocalSettings() {
  try {
    const value = JSON.parse(localStorage.getItem(localSettingsKey) || '{}') as Partial<ServiceSettings>
    for (const key of ['lowStockAlert', 'orderMessage'] as const) {
      const storedValue = value[key]
      if (typeof storedValue === 'boolean') settings[key] = storedValue
    }
  } catch {
    // Invalid local data falls back to the defaults.
  }
  savedSettings.value = { ...settings }
}

async function loadConfiguration() {
  try {
    const response = await systemConfigurationApi.get()
    reservationServiceConfigSupported.value = Boolean(response.reservationTimeRangesByService
      && reservationServiceIds.every(serviceId => Array.isArray(response.reservationTimeRangesByService[serviceId]))
      && response.reservationSettingsByService
      && reservationServiceIds.every(serviceId => response.reservationSettingsByService[serviceId] !== undefined))
    orderingSettingSupported.value = typeof response.onlineOrderingEnabled === 'boolean'
      && ['ANYTIME', 'WITHIN_MINUTES', 'NEVER'].includes(response.orderCancellationMode)
      && Number.isInteger(response.orderCancellationWindowMinutes)
      && Number.isInteger(response.perUserProductLimit)
      && Number.isInteger(response.perOrderProductLimit)
    if (!orderingSettingSupported.value)
      errorMessage.value = '当前后台服务版本不支持点餐和限购设置，请更新并重启后端服务。'
    const result = normalizeConfiguration(response)
    Object.assign(configuration, result)
    savedConfiguration.value = cloneConfiguration(result)
  } catch (error) {
    orderingSettingSupported.value = false
    errorMessage.value = error instanceof Error ? error.message : '系统配置加载失败。'
  } finally {
    loading.value = false
  }
}

async function loadProductTypes() {
  try {
    productTypes.value = await productTypeApi.list()
  } catch (error) {
    productTypeError.value = error instanceof Error ? error.message : '菜品类型加载失败。'
  }
}

async function addProductType() {
  const name = newProductTypeName.value.trim()
  if (!name) {
    ElMessage.warning('请输入菜品类型名称。')
    return
  }
  if (productTypes.value.some(type => type.name.toLocaleLowerCase() === name.toLocaleLowerCase())) {
    ElMessage.warning('这个菜品类型已经存在。')
    return
  }
  addingProductType.value = true
  productTypeError.value = ''
  try {
    const created = await productTypeApi.create(name)
    productTypes.value = [...productTypes.value, created].sort((left, right) => left.sortOrder - right.sortOrder)
    newProductTypeName.value = ''
    ElMessage.success('菜品类型已添加。')
  } catch (error) {
    productTypeError.value = error instanceof Error ? error.message : '菜品类型添加失败。'
  } finally {
    addingProductType.value = false
  }
}

function setTypeImageInput(name: string, element: unknown) {
  if (element instanceof HTMLInputElement) typeImageInputs.set(name, element)
  else typeImageInputs.delete(name)
}

function chooseTypeImage(name: string) {
  typeImageInputs.get(name)?.click()
}

async function uploadTypeImage(type: ProductTypeSetting, event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) {
    ElMessage.warning('菜品类型图片仅支持 PNG、JPEG 或 WebP 格式。')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('菜品类型图片不能超过 2 MB。')
    return
  }
  uploadingTypeName.value = type.name
  productTypeError.value = ''
  try {
    const uploaded = await productApi.uploadImage(file)
    const updated = await productTypeApi.updateImage(type.name, uploaded.imageUrl)
    productTypes.value = productTypes.value.map(item => item.name === type.name ? updated : item)
    ElMessage.success(`${type.name}图片已更新。`)
  } catch (error) {
    productTypeError.value = error instanceof Error ? error.message : '菜品类型图片上传失败。'
  } finally {
    uploadingTypeName.value = ''
  }
}

async function removeTypeImage(type: ProductTypeSetting) {
  try {
    await ElMessageBox.confirm(`确认移除“${type.name}”类型图片吗？`, '确认移除图片', {
      type: 'warning',
      confirmButtonText: '移除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  uploadingTypeName.value = type.name
  try {
    const updated = await productTypeApi.updateImage(type.name, null)
    productTypes.value = productTypes.value.map(item => item.name === type.name ? updated : item)
    ElMessage.success(`${type.name}图片已移除。`)
  } catch (error) {
    productTypeError.value = error instanceof Error ? error.message : '菜品类型图片移除失败。'
  } finally {
    uploadingTypeName.value = ''
  }
}

async function removeProductType(type: ProductTypeSetting) {
  try {
    await ElMessageBox.confirm(`确认移除“${type.name}”类型吗？如果仍有菜品使用该类型，需要先调整这些菜品的分类。`, '确认移除菜品类型', {
      type: 'warning',
      confirmButtonText: '移除类型',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  uploadingTypeName.value = type.name
  productTypeError.value = ''
  try {
    await productTypeApi.remove(type.name)
    productTypes.value = productTypes.value.filter(item => item.name !== type.name)
    ElMessage.success(`“${type.name}”类型已移除。`)
  } catch (error) {
    productTypeError.value = error instanceof Error ? error.message : '菜品类型移除失败。'
    ElMessage.error(productTypeError.value)
  } finally {
    uploadingTypeName.value = ''
  }
}

async function save() {
  if (!hasChanges.value) return
  if (configurationChanged.value && (!configuration.weeklySaleDays.length || !configuration.monthlySaleDays.length)) {
    errorMessage.value = '每周和每月售卖日期都至少需要选择一天。'
    return
  }
  saving.value = true
  errorMessage.value = savedConfiguration.value ? '' : errorMessage.value
  try {
    if (configurationChanged.value) {
      const response = await systemConfigurationApi.update(cloneConfiguration(configuration))
      const result = normalizeConfiguration(response)
      const supportsOrderingSettings = ['ANYTIME', 'WITHIN_MINUTES', 'NEVER'].includes(response.orderCancellationMode)
        && Number.isInteger(response.orderCancellationWindowMinutes)
        && Number.isInteger(response.perUserProductLimit)
        && Number.isInteger(response.perOrderProductLimit)
      if (typeof response.onlineOrderingEnabled !== 'boolean' || !supportsOrderingSettings) {
        orderingSettingSupported.value = false
        throw new Error('当前后台服务版本不支持保存点餐及限购设置，请更新并重启后端服务。')
      }
      if (!reservationServiceConfigSupported.value
        || !sameReservationTimeRangesByService(result.reservationTimeRangesByService, configuration.reservationTimeRangesByService)
        || !sameReservationSettingsByService(result.reservationSettingsByService, configuration.reservationSettingsByService))
        throw new Error('后台未能保存理发和洗车的独立预约规则，请刷新后重试。')
      if (response.reservationOpen !== configuration.reservationOpen)
        throw new Error('后台未能保存预约规则，请刷新后重试。')
      if (response.onlineOrderingEnabled !== configuration.onlineOrderingEnabled
        || response.orderCancellationMode !== configuration.orderCancellationMode
        || response.orderCancellationWindowMinutes !== configuration.orderCancellationWindowMinutes
        || response.perUserProductLimit !== configuration.perUserProductLimit
        || response.perOrderProductLimit !== configuration.perOrderProductLimit)
        throw new Error('后台未能保存点餐设置，请刷新后重试。')
      Object.assign(configuration, result)
      savedConfiguration.value = cloneConfiguration(result)
    }
    localStorage.setItem(localSettingsKey, JSON.stringify(settings))
    savedSettings.value = { ...settings }
    ElMessage.success('设置已保存。')
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '设置保存失败。'
  } finally {
    saving.value = false
  }
}

function reset() {
  if (savedConfiguration.value) Object.assign(configuration, cloneConfiguration(savedConfiguration.value))
  Object.assign(settings, savedSettings.value)
}

function chooseAllDays(mode: 'WEEKLY' | 'MONTHLY_DATE') {
  if (mode === 'WEEKLY') configuration.weeklySaleDays = weekDays.map(day => day.value)
  else configuration.monthlySaleDays = [...monthDays]
}

function clearDays(mode: 'WEEKLY' | 'MONTHLY_DATE') {
  if (mode === 'WEEKLY') configuration.weeklySaleDays = []
  else configuration.monthlySaleDays = []
}

onMounted(() => {
  loadLocalSettings()
  void loadConfiguration()
  void loadProductTypes()
})
</script>

<template>
  <div class="settings-page">
    <div class="page-heading">
      <div><h2>点餐与预约设置</h2><p>分别管理点餐和预约服务规则。</p></div>
      <div class="page-actions">
        <el-tag v-if="hasChanges" type="warning" effect="light">有未保存的修改</el-tag>
        <el-button :disabled="!hasChanges || saving" @click="reset">恢复已保存</el-button>
        <el-button type="primary" :loading="saving" :disabled="loading || !hasChanges" @click="save">保存设置</el-button>
      </div>
    </div>

    <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" class="settings-alert" />
    <div v-loading="loading" class="settings-content">
      <el-tabs v-model="activeTab" class="settings-tabs">
        <el-tab-pane label="点餐设置" name="ordering">
      <section class="domain panel">
        <header class="domain-heading"><span class="domain-icon">▤</span><div><h3>点餐</h3><p>点餐服务、菜单周期和订单数据。</p></div></header>
        <section class="domain-card">
          <h4>点餐服务</h4><p class="section-caption">控制员工小程序中的点餐入口与提醒。</p>
          <div class="setting-row"><div><strong>开放在线点餐</strong><span>{{ orderingSettingSupported ? '关闭后隐藏小程序点餐入口，并阻止提交订单。' : '当前后台服务版本不支持点餐和限购配置，请先更新并重启后端服务。' }}</span></div><el-switch v-model="configuration.onlineOrderingEnabled" :disabled="!orderingSettingSupported" /></div>
          <div class="setting-row"><div><strong>低库存提醒</strong><span>菜品库存低于 10 份时显示提醒。</span></div><el-switch v-model="settings.lowStockAlert" /></div>
          <div class="setting-row"><div><strong>订单状态通知</strong><span>订单状态变化时为员工生成消息。</span></div><el-switch v-model="settings.orderMessage" /></div>
        </section>
        <section class="domain-card">
          <h4>订单取消规则</h4>
          <p class="section-caption">规则仅作用于待备餐订单；开始备餐后不能由员工取消。</p>
          <div class="rule-row cancellation-rule-row" :class="{ 'single-rule': configuration.orderCancellationMode !== 'WITHIN_MINUTES' }">
            <label>取消方式
              <el-select v-model="configuration.orderCancellationMode" :disabled="!savedConfiguration || !orderingSettingSupported">
                <el-option label="待备餐期间随时可以取消" value="ANYTIME" />
                <el-option label="下单后限时可以取消" value="WITHIN_MINUTES" />
                <el-option label="下单后不能取消" value="NEVER" />
              </el-select>
            </label>
            <label v-if="configuration.orderCancellationMode === 'WITHIN_MINUTES'">可取消时长（分钟）
              <el-input-number v-model="configuration.orderCancellationWindowMinutes" :min="1" :max="1440" :disabled="!savedConfiguration || !orderingSettingSupported" />
            </label>
          </div>
          <p v-if="configuration.orderCancellationMode === 'WITHIN_MINUTES'" class="section-caption cancellation-hint">员工在下单后 {{ configuration.orderCancellationWindowMinutes }} 分钟内可取消，超过时限后不能取消。</p>
        </section>
        <section class="domain-card">
          <h4>菜品限购规则</h4>
          <p class="section-caption">每人每菜按同一天累计，跨餐次共享额度；已取消订单不计入限购数量。</p>
          <div class="rule-row product-limit-row">
            <label>每人每菜累计限购（份）
              <el-input-number v-model="configuration.perUserProductLimit" :min="1" :max="100" :disabled="!savedConfiguration || !orderingSettingSupported" />
            </label>
            <label>单次下单每菜限购（份）
              <el-input-number v-model="configuration.perOrderProductLimit" :min="1" :max="100" :disabled="!savedConfiguration || !orderingSettingSupported" />
            </label>
          </div>
          <p class="section-caption cancellation-hint">服务端会同时校验两项上限，用户取消订单后可重新下单。</p>
        </section>
        <section class="domain-card">
          <h4>菜品售卖周期</h4><p class="section-caption">选择菜单按星期循环，或按每月日期安排。</p>
          <div class="mode-grid">
            <button type="button" role="radio" :disabled="!savedConfiguration" :aria-checked="configuration.menuSaleMode === 'WEEKLY'" class="mode-card" :class="{ selected: configuration.menuSaleMode === 'WEEKLY' }" @click="configuration.menuSaleMode = 'WEEKLY'"><span class="mode-check">{{ configuration.menuSaleMode === 'WEEKLY' ? '✓' : '' }}</span><strong>每周售卖</strong><span>按周一至周日循环安排菜单。</span></button>
            <button type="button" role="radio" :disabled="!savedConfiguration" :aria-checked="configuration.menuSaleMode === 'MONTHLY_DATE'" class="mode-card" :class="{ selected: configuration.menuSaleMode === 'MONTHLY_DATE' }" @click="configuration.menuSaleMode = 'MONTHLY_DATE'"><span class="mode-check">{{ configuration.menuSaleMode === 'MONTHLY_DATE' ? '✓' : '' }}</span><strong>按每月日期售卖</strong><span>按每月具体日期安排菜单。</span></button>
          </div>
          <div class="day-picker">
            <div class="day-picker-head"><strong>{{ configuration.menuSaleMode === 'WEEKLY' ? `选择售卖星期（已选 ${configuration.weeklySaleDays.length} / 7 天）` : `选择每月售卖日（已选 ${configuration.monthlySaleDays.length} / 31 日）` }}</strong><div><el-button link type="primary" :disabled="!savedConfiguration" @click="chooseAllDays(configuration.menuSaleMode)">全选</el-button><el-button link :disabled="!savedConfiguration" @click="clearDays(configuration.menuSaleMode)">清空</el-button></div></div>
            <el-checkbox-group v-if="configuration.menuSaleMode === 'WEEKLY'" v-model="configuration.weeklySaleDays" class="weekly-days" :disabled="!savedConfiguration"><el-checkbox-button v-for="day in weekDays" :key="day.value" :label="day.value">{{ day.label }}</el-checkbox-button></el-checkbox-group>
            <el-checkbox-group v-else v-model="configuration.monthlySaleDays" class="monthly-days" :disabled="!savedConfiguration"><el-checkbox-button v-for="day in monthDays" :key="day" :label="day">{{ day }}日</el-checkbox-button></el-checkbox-group>
          </div>
        </section>
        <section class="domain-card">
          <h4>售卖时间类型</h4><p class="section-caption">设置早餐、中餐、晚餐和夜宵的供应时段。配置时间段即启用，清空后禁用。</p>
          <div class="meal-period-grid">
            <div v-for="meal in mealOptions" :key="meal.key" class="meal-period-card">
              <div class="meal-period-heading"><strong>{{ meal.label }}</strong><el-tag size="small" :type="configuration.mealPeriods[meal.key] ? 'success' : 'info'">{{ configuration.mealPeriods[meal.key] ? '已启用' : '已禁用' }}</el-tag></div>
              <el-time-picker :model-value="mealTimeValue(meal.key)" is-range format="HH:mm" value-format="HH:mm:ss" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" :disabled="!savedConfiguration" :aria-label="`${meal.label}售卖时间段`" @update:model-value="setMealTime(meal.key, $event)" />
              <div class="meal-period-footer"><span>{{ configuration.mealPeriods[meal.key] ? '员工可在此时段选择该餐次' : '未设置时间段，不开放此餐次' }}</span><el-button link type="danger" :disabled="!savedConfiguration || !configuration.mealPeriods[meal.key]" @click="setMealTime(meal.key, null)">清空</el-button></div>
            </div>
          </div>
        </section>
        <section class="domain-card">
          <h4>菜品类型</h4><p class="section-caption">添加菜品分类，并为每种类型上传图片。菜品管理会使用这里的类型选项和图片。</p>
          <div class="type-add-row"><el-input v-model="newProductTypeName" maxlength="32" placeholder="输入菜品类型名称" @keyup.enter="addProductType" /><el-button type="primary" :loading="addingProductType" @click="addProductType">添加类型</el-button></div>
          <el-alert v-if="productTypeError" :title="productTypeError" type="error" :closable="false" class="type-error" />
          <div class="product-type-list">
            <article v-for="type in productTypes" :key="type.name" class="product-type-row">
              <el-image v-if="type.imageUrl" class="product-type-image" :src="type.imageUrl" :preview-src-list="[type.imageUrl]" preview-teleported fit="cover"><template #error><div class="product-type-placeholder">图片加载失败</div></template></el-image>
              <div v-else class="product-type-placeholder">暂无图片</div>
              <div class="product-type-detail"><strong>{{ type.name }}</strong><span>{{ type.imageUrl ? '已设置类型图片' : '尚未设置类型图片' }}</span></div>
              <input :ref="element => setTypeImageInput(type.name, element)" class="type-image-input" type="file" accept="image/png,image/jpeg,image/webp" @change="uploadTypeImage(type, $event)">
              <el-button plain :loading="uploadingTypeName === type.name" :disabled="Boolean(uploadingTypeName)" @click="chooseTypeImage(type.name)">{{ type.imageUrl ? '更换图片' : '上传图片' }}</el-button>
              <el-button v-if="type.imageUrl" link type="danger" :disabled="Boolean(uploadingTypeName)" @click="removeTypeImage(type)">移除图片</el-button>
              <el-button link type="danger" :disabled="Boolean(uploadingTypeName)" @click="removeProductType(type)">移除类型</el-button>
            </article>
          </div>
        </section>
      </section>
        </el-tab-pane>
        <el-tab-pane label="预约设置" name="reservation">
      <section class="domain panel">
        <header class="domain-heading"><span class="domain-icon reservation-icon">◷</span><div><h3>预约</h3><p>预约入口、可约规则和预约数据。</p></div></header>
        <section class="domain-card">
          <h4>统一预约开关</h4><p class="section-caption">关闭后，理发和洗车都无法提交新预约；日期规则、时段和容量分别配置。</p>
          <div class="setting-row"><div><strong>开放服务预约</strong><span>此开关同时控制理发预约和洗车预约。</span></div><el-switch v-model="configuration.reservationOpen" /></div>
        </section>
        <section class="domain-card">
          <h4>服务预约配置</h4><p class="section-caption">理发与洗车的预约方式、日期范围、时间边界、自动完成和时段容量互不影响。</p>
          <el-alert v-if="savedConfiguration && !reservationServiceConfigSupported" title="当前后台服务版本尚不支持理发和洗车分别配置预约规则，请更新并重启后端服务。" type="warning" :closable="false" show-icon />
          <div class="reservation-service-tabs" role="tablist" aria-label="选择要配置的预约服务">
            <button v-for="service in reservationServices" :key="service.id" type="button" role="tab" :aria-selected="activeReservationService === service.id" class="reservation-service-tab" :class="{ selected: activeReservationService === service.id }" @click="activeReservationService = service.id">
              <span>{{ service.label }}</span><small>{{ configuration.reservationTimeRangesByService[service.id].length }} 个时段</small>
            </button>
          </div>
          <div class="rule-row reservation-day-count-row"><label>可预约日期数（包含当天）<el-input-number v-model="configuration.reservationSettingsByService[activeReservationService].dayCount" :min="1" :max="31" :disabled="!savedConfiguration || !reservationServiceConfigSupported" /><span class="row-secondary">例如 1 显示今天，2 显示今天和明天。</span></label></div>
          <h4 class="reservation-subheading">定期休息日</h4><p class="section-caption">选择每周休息日或每月固定休息日期；未勾选日期时，该规则不会关闭任何一天。</p>
          <el-radio-group v-model="configuration.reservationSettingsByService[activeReservationService].restDayMode" class="rest-day-mode" :disabled="!savedConfiguration || !reservationServiceConfigSupported">
            <el-radio-button value="WEEKLY">每周休息</el-radio-button>
            <el-radio-button value="MONTHLY_DATE">每月休息</el-radio-button>
          </el-radio-group>
          <div v-if="configuration.reservationSettingsByService[activeReservationService].restDayMode === 'WEEKLY'" class="rest-day-picker">
            <span>每周休息日</span>
            <el-checkbox-group v-model="configuration.reservationSettingsByService[activeReservationService].weeklyRestDays" :disabled="!savedConfiguration || !reservationServiceConfigSupported">
              <el-checkbox-button v-for="day in restWeekDays" :key="day.value" :value="day.value">{{ day.label }}</el-checkbox-button>
            </el-checkbox-group>
          </div>
          <div v-else class="rest-day-picker monthly-rest-picker">
            <span>每月休息日期</span>
            <el-checkbox-group v-model="configuration.reservationSettingsByService[activeReservationService].monthlyRestDays" :disabled="!savedConfiguration || !reservationServiceConfigSupported">
              <el-checkbox-button v-for="day in monthDays" :key="day" :value="day">{{ day }}日</el-checkbox-button>
            </el-checkbox-group>
          </div>
          <h4 class="reservation-subheading">预约日期方式</h4><p class="section-caption">单日期每次预约一个日期，多日期可以一次勾选多个日期。</p>
          <div class="mode-grid">
            <button type="button" role="radio" :disabled="!savedConfiguration || !reservationServiceConfigSupported" :aria-checked="configuration.reservationSettingsByService[activeReservationService].dateMode === 'SINGLE_DATE'" class="mode-card" :class="{ selected: configuration.reservationSettingsByService[activeReservationService].dateMode === 'SINGLE_DATE' }" @click="configuration.reservationSettingsByService[activeReservationService].dateMode = 'SINGLE_DATE'"><span class="mode-check">{{ configuration.reservationSettingsByService[activeReservationService].dateMode === 'SINGLE_DATE' ? '✓' : '' }}</span><strong>单日期预约</strong><span>一次提交一条预约，适合按次安排服务。</span></button>
            <button type="button" role="radio" :disabled="!savedConfiguration || !reservationServiceConfigSupported" :aria-checked="configuration.reservationSettingsByService[activeReservationService].dateMode === 'MULTIPLE_DATES'" class="mode-card" :class="{ selected: configuration.reservationSettingsByService[activeReservationService].dateMode === 'MULTIPLE_DATES' }" @click="configuration.reservationSettingsByService[activeReservationService].dateMode = 'MULTIPLE_DATES'"><span class="mode-check">{{ configuration.reservationSettingsByService[activeReservationService].dateMode === 'MULTIPLE_DATES' ? '✓' : '' }}</span><strong>多日期预约</strong><span>一次勾选多个日期并分别创建记录。</span></button>
          </div>
          <div class="rule-row reservation-cutoff-row"><label>可预约截止位置<el-select v-model="configuration.reservationSettingsByService[activeReservationService].availabilityBoundary" :disabled="!savedConfiguration || !reservationServiceConfigSupported"><el-option value="START_AFTER" label="区间开始后" /><el-option value="END_BEFORE" label="区间结束前" /></el-select></label><label>分钟数<el-input-number v-model="configuration.reservationSettingsByService[activeReservationService].availabilityMinutes" :min="0" :max="999" :disabled="!savedConfiguration || !reservationServiceConfigSupported" /></label><span class="row-secondary">按所选位置偏移分钟数后，停止接受该时段预约。</span></div>
          <div class="setting-row"><div><strong>自动完成已过时段</strong><span>该服务时段结束后自动将待服务预约标记为已完成。</span></div><el-switch v-model="configuration.reservationSettingsByService[activeReservationService].autoComplete" :disabled="!savedConfiguration || !reservationServiceConfigSupported" /></div>
          <h4 class="reservation-subheading">预约时间区间与容量</h4><p class="section-caption">每项服务分别维护可预约区间和每个区间的预约数量。</p>
          <div v-for="(range, index) in configuration.reservationTimeRangesByService[activeReservationService]" :key="`${activeReservationService}-${index}`" class="reservation-time-row">
            <el-time-picker :model-value="reservationTimeRangeValue(activeReservationService, index)" is-range format="HH:mm" value-format="HH:mm" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" :clearable="false" :disabled="!savedConfiguration || !reservationServiceConfigSupported" :aria-label="`${reservationServices.find(service => service.id === activeReservationService)?.label}时间区间 ${index + 1}`" @update:model-value="setReservationTimeRange(activeReservationService, index, $event)" />
            <label class="reservation-capacity">可预约数量<el-input-number v-model="range.capacity" :min="1" :max="999" :disabled="!savedConfiguration || !reservationServiceConfigSupported" /></label>
            <el-button link type="danger" :disabled="!savedConfiguration || !reservationServiceConfigSupported || configuration.reservationTimeRangesByService[activeReservationService].length <= 1" @click="removeReservationTimeRange(activeReservationService, index)">删除</el-button>
          </div>
          <el-button plain :disabled="!savedConfiguration || !reservationServiceConfigSupported" @click="addReservationTimeRange(activeReservationService)">＋ 添加{{ reservationServices.find(service => service.id === activeReservationService)?.label }}时间区间</el-button>
        </section>
      </section>
        </el-tab-pane>
      </el-tabs>
    </div>
    <div class="configuration-note"><span>i</span><p>点餐规则与预约配置会保存到服务端；预约开放状态统一控制理发和洗车，其他预约规则分别生效。</p></div>
  </div>
</template>

<style scoped>
.settings-page{width:100%;max-width:1380px;margin:0 auto;color:#39251e}
.settings-page .page-heading{align-items:flex-end;margin-bottom:22px}
.settings-page .page-heading h2{color:#39251e;font-size:20px;font-weight:650}
.settings-page .page-heading p{color:#776359;font-size:13px}
.page-actions{display:flex;align-items:center;gap:9px}.settings-alert{margin-bottom:16px}
.settings-alert :deep(.el-alert){border:1px solid #f0c6b8;background:#fff4ef;color:#9f3514}
.settings-content{min-height:400px}
.settings-tabs :deep(.el-tabs__header){margin:0 0 20px;padding:6px;border:1px solid #ede5dd;border-radius:16px;background:#fff}
.settings-tabs :deep(.el-tabs__nav-wrap::after){display:none}
.settings-tabs :deep(.el-tabs__nav){display:flex;width:100%;border:0}
.settings-tabs :deep(.el-tabs__item){flex:1;height:48px;padding:0 24px!important;border:0!important;border-radius:11px;color:#776359;font-size:14px;text-align:center;transition:background .18s,color .18s}
.settings-tabs :deep(.el-tabs__item:hover){color:#39251e}
.settings-tabs :deep(.el-tabs__item.is-active){background:#fff2e4;color:#b5491c;font-weight:650;box-shadow:inset 0 -2px #da5415}
.settings-tabs :deep(.el-tabs__active-bar){display:none}
.settings-tabs :deep(.el-tabs__content){overflow:visible}
.domain{display:flex;flex-direction:column;gap:16px;padding:22px;border:1px solid #ede5dd;border-radius:16px;background:#fff;box-shadow:0 8px 26px rgba(81,43,16,.06)}
.domain-heading{display:flex;align-items:center;gap:13px;padding-bottom:17px;border-bottom:1px solid #f1e7df}
.domain-icon{display:grid;place-items:center;width:42px;height:42px;flex:none;border:1px solid #f1c6ae;border-radius:13px;background:#fff2e4;color:#c9420b;font-size:19px}
.reservation-icon{border-color:#d5e2e8;background:#edf4f8;color:#6e91a4}
.domain-heading h3{margin:0;color:#39251e;font-size:17px}
.domain-heading p{margin:5px 0 0;color:#776359;font-size:12px}
.domain-card{padding:17px;border:1px solid #f0e7df;border-radius:12px;background:#fffdf7}
.domain-card h4{margin:0;color:#39251e;font-size:14px;font-weight:620}
.section-caption{margin:6px 0 12px;color:#86766d;font-size:12px;line-height:1.6}
.setting-row{display:flex;align-items:center;justify-content:space-between;gap:16px;padding:14px 0;border-top:1px solid #f5eee7}
.setting-row strong,.setting-row span{display:block}
.setting-row strong{color:#39251e;font-size:13px;font-weight:600}
.setting-row span{margin-top:5px;color:#776359;font-size:12px;line-height:1.5}
.reservation-service-tabs{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin:12px 0 15px}
.reservation-service-tab{display:flex;min-height:48px;align-items:center;justify-content:space-between;gap:12px;padding:0 14px;border:1px solid #ede5dd;border-radius:10px;background:#fff;color:#645248;text-align:left;transition:border-color .18s,background .18s,color .18s}
.reservation-service-tab:hover{border-color:#e9aa8a;background:#fffdf7}
.reservation-service-tab.selected{border-color:#da5415;background:#fff2e4;color:#b5491c}
.reservation-service-tab>span{font-size:13px;font-weight:600}
.reservation-service-tab small{color:#9b8c82;font-size:11px}
.reservation-service-tab.selected small{color:#b5491c}
.reservation-subheading{margin-top:18px!important}
.rest-day-mode{margin:1px 0 13px}
.rest-day-picker{display:flex;flex-direction:column;gap:9px;padding:13px;border:1px solid #f0e7df;border-radius:10px;background:#fff}
.rest-day-picker>span{color:#776359;font-size:12px}
.rest-day-picker :deep(.el-checkbox-group){display:flex;flex-wrap:wrap;gap:6px}
.rest-day-picker :deep(.el-checkbox-button){margin:0}
.rest-day-picker :deep(.el-checkbox-button__inner){min-width:44px;padding:7px 9px;border:1px solid #ede5dd;border-left:1px solid #ede5dd;border-radius:7px;background:#fff;color:#776359;box-shadow:none;font-size:11px}
.rest-day-picker :deep(.el-checkbox-button.is-checked .el-checkbox-button__inner){border-color:#da5415;background:#fff2e4;color:#b5491c;box-shadow:none}
.monthly-rest-picker :deep(.el-checkbox-button__inner){min-width:48px}
.reservation-time-row{display:flex;flex-wrap:wrap;align-items:center;gap:12px;margin:11px 0}
.reservation-time-row :deep(.el-date-editor){width:310px;max-width:100%}
.reservation-capacity{display:flex;align-items:center;gap:9px;color:#776359;font-size:12px}
.reservation-capacity :deep(.el-input-number){width:125px}
.mode-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.mode-card{position:relative;display:flex;min-height:118px;flex-direction:column;align-items:flex-start;padding:16px;border:1px solid #ede5dd;border-radius:12px;background:#fff;color:#645248;text-align:left;cursor:pointer;transition:border-color .18s,background .18s,box-shadow .18s}
.mode-card:hover{border-color:#e9aa8a;background:#fffdf7}
.mode-card.selected{border-color:#da5415;background:#fff7f1;box-shadow:0 0 0 2px #fff2e4}
.mode-card:disabled{cursor:default;opacity:.68}
.mode-card strong{padding-right:26px;color:#39251e;font-size:13px}
.mode-card>span:not(.mode-check){margin-top:9px;color:#776359;font-size:12px;line-height:1.55}
.mode-card small{margin-top:auto;padding-top:8px;color:#b5491c;font-size:11px}
.mode-check{position:absolute;top:13px;right:13px;display:grid;place-items:center;width:20px;height:20px;border:1px solid #d8c8bc;border-radius:50%;color:#fff;font-size:11px}
.mode-card.selected .mode-check{border-color:#da5415;background:#da5415}
.day-picker{margin-top:12px;padding:14px;border:1px solid #f0e7df;border-radius:11px;background:#fff}
.day-picker-head{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-bottom:10px}
.day-picker-head strong{color:#645248;font-size:12px}
.weekly-days{display:flex;flex-wrap:wrap;gap:7px}
.monthly-days{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:6px}
.monthly-days :deep(.el-checkbox-button){margin:0}
.monthly-days :deep(.el-checkbox-button__inner){width:100%;padding:7px 2px;border:1px solid #ede5dd;border-left:1px solid #ede5dd;border-radius:7px;background:#fff;color:#776359;box-shadow:none;font-size:11px}
.monthly-days :deep(.el-checkbox-button.is-checked .el-checkbox-button__inner){border-color:#da5415;background:#fff2e4;color:#b5491c;box-shadow:none}
.type-add-row{display:flex;gap:9px}
.type-add-row .el-input{min-width:0;flex:1}
.type-error{margin-top:11px}
.product-type-list{display:flex;flex-direction:column;margin-top:12px}
.product-type-row{display:flex;align-items:center;gap:12px;padding:12px 0;border-top:1px solid #f5eee7}
.product-type-image,.product-type-placeholder{width:52px;height:52px;flex:none;border:1px solid #ede5dd;border-radius:10px;background:#fff2e4}
.product-type-placeholder{display:grid;place-items:center;color:#86766d;font-size:11px}
.product-type-detail{display:flex;min-width:0;flex:1;flex-direction:column;gap:4px}
.product-type-detail strong{color:#39251e;font-size:13px}
.product-type-detail span{color:#9b8c82;font-size:11px}
.type-image-input{display:none}
.meal-period-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.meal-period-card{min-width:0;padding:14px;border:1px solid #f0e7df;border-radius:11px;background:#fff}
.meal-period-heading{display:flex;align-items:center;justify-content:space-between;margin-bottom:11px;color:#39251e;font-size:13px}
.meal-period-card :deep(.el-date-editor){width:100%}
.meal-period-footer{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-top:9px;color:#776359;font-size:11px}
.rule-row{display:grid;grid-template-columns:1fr 1fr;gap:12px;padding:13px 0;border-top:1px solid #f5eee7}
.rule-row label{display:flex;flex-direction:column;gap:8px;color:#776359;font-size:12px}
.reservation-day-count-row{grid-template-columns:1fr}
.reservation-day-count-row :deep(.el-input-number){width:190px}
.reservation-cutoff-row :deep(.el-select),.reservation-cutoff-row :deep(.el-input-number){width:100%}
.reservation-cutoff-row .row-secondary{grid-column:1/-1;color:#776359}
.product-limit-row :deep(.el-input-number){width:100%}
.cancellation-rule-row :deep(.el-select),.cancellation-rule-row :deep(.el-input-number){width:100%}
.cancellation-rule-row.single-rule{grid-template-columns:1fr}
.cancellation-hint{margin:0}
.settings-page :deep(.el-input__wrapper),.settings-page :deep(.el-select__wrapper){min-height:40px;border:1px solid #dad0c7;border-radius:9px;background:#fff;box-shadow:none}
.settings-page :deep(.el-input__wrapper:hover),.settings-page :deep(.el-select__wrapper:hover){box-shadow:0 0 0 1px #c9bcb1 inset}
.settings-page :deep(.el-input__wrapper.is-focus),.settings-page :deep(.el-select__wrapper.is-focused){border-color:#da5415;box-shadow:0 0 0 1px #da5415 inset}
.settings-page :deep(.el-input__inner),.settings-page :deep(.el-select__selected-item),.settings-page :deep(.el-range-input){color:#39251e}
.settings-page :deep(.el-input__inner::placeholder),.settings-page :deep(.el-range-input::placeholder){color:#82766d}
.settings-page :deep(.el-input-number){--el-input-bg-color:#fff;--el-input-border-color:#dad0c7;--el-input-hover-border-color:#c9bcb1;--el-input-focus-border-color:#da5415}
.settings-page :deep(.el-input-number__increase),.settings-page :deep(.el-input-number__decrease){border-color:#ede5dd;background:#fffdf7;color:#776359}
.settings-page :deep(.el-input-number__increase:hover),.settings-page :deep(.el-input-number__decrease:hover){color:#b5491c}
.settings-page :deep(.el-checkbox-button__inner){border-color:#ede5dd;background:#fff;color:#776359;box-shadow:none}
.settings-page :deep(.el-checkbox-button.is-checked .el-checkbox-button__inner){border-color:#da5415;background:#fff2e4;color:#b5491c;box-shadow:none}
.configuration-note{display:flex;align-items:flex-start;gap:11px;margin-top:18px;padding:15px 17px;border:1px solid #f1dfce;border-radius:12px;background:#fff8ef;color:#776359}
.configuration-note>span{display:grid;place-items:center;width:20px;height:20px;flex:none;border-radius:50%;background:#fff2e4;color:#b5491c;font-size:11px;font-weight:700}
.configuration-note p{margin:1px 0 0;font-size:12px;line-height:1.65}
@media(max-width:950px){.domain{padding:17px}}
@media(max-width:680px){.settings-page .page-heading{align-items:flex-start;flex-direction:column;gap:13px}.page-actions{flex-wrap:wrap;justify-content:flex-start}.domain{padding:14px}.domain-card{padding:13px}.mode-grid,.meal-period-grid{grid-template-columns:1fr}.rule-row{grid-template-columns:1fr}.monthly-days{grid-template-columns:repeat(5,minmax(0,1fr))}.reservation-service-tabs{grid-template-columns:1fr 1fr;gap:7px}.reservation-service-tab{align-items:flex-start;flex-direction:column;justify-content:center;gap:3px;padding:9px 10px}.reservation-time-row :deep(.el-date-editor){width:100%}.reservation-capacity{width:100%;justify-content:space-between}}
</style>
