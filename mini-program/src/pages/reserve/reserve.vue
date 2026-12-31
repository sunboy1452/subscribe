<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import MiniShell from '@/components/MiniShell.vue'
import { getLocalDateString } from '@/data/demo'
import { useReservationApi, type ReservationServiceOption, type ReservationSlotOption } from '@/api/useReservationApi'
import { useOrderStore } from '@/stores/order'
import { useSystemConfigurationStore } from '@/stores/systemConfiguration'

const store = useOrderStore()
const reservationApi = useReservationApi()
const configurationStore = useSystemConfigurationStore()
const type = ref('理发预约')
const serviceTypes = ref<ReservationServiceOption[]>([])
const selectedDates = ref([getLocalDateString()])
const time = ref('')
const timeOptions = ref<ReservationSlotOption[]>([])
const submitting = ref(false)
const loadingOptions = ref(false)
const optionsError = ref('')
const reservationOpen = ref(true)
let optionsRequest = 0

const activeReservationSettings = computed(() => {
  const serviceId = serviceTypes.value.find(service => service.name === type.value)?.id
    ?? (type.value.includes('洗车') ? 'wash' : 'haircut')
  return configurationStore.configuration.reservationSettingsByService[serviceId === 'wash' ? 'wash' : 'haircut']
})
const dateOptions = computed(() => {
  const result: { value: string; weekDay: string; label: string; closed: boolean }[] = []
  const dayCount = Math.max(1, Math.min(31, activeReservationSettings.value.dayCount))
  const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  for (let index = 0; index < dayCount; index++) {
    const date = new Date()
    date.setDate(date.getDate() + index)
    const value = getLocalDateString(date)
    result.push({
      value,
      weekDay: index === 0 ? '今天' : weekDays[date.getDay()],
      label: `${date.getMonth() + 1}月${date.getDate()}日`,
      closed: isRestDay(value),
    })
  }
  return result
})
const dateModeHint = computed(() => activeReservationSettings.value.dateMode === 'MULTIPLE_DATES'
  ? `可多选日期 · 已选 ${selectedDates.value.length} 天`
  : '请选择一个预约日期')
const hasAvailableSlot = computed(() => timeOptions.value.some(slot => slot.available && slot.remaining > 0))
const selectedSlot = computed(() => timeOptions.value.find(slot => slot.time === time.value && slot.available && slot.remaining > 0) ?? null)
const canSubmit = computed(() => !submitting.value && !loadingOptions.value && reservationOpen.value && selectedDates.value.length > 0 && selectedSlot.value !== null)
const submitLabel = computed(() => submitting.value
  ? '正在提交…'
  : loadingOptions.value
    ? '正在查询时段…'
    : !reservationOpen.value
      ? '预约暂未开放'
      : selectedSlot.value
        ? '确认预约'
        : '请选择可预约时段')

function isRestDay(date: string) {
  const settings = activeReservationSettings.value
  if (settings.restDayMode === 'MONTHLY_DATE') return settings.monthlyRestDays.includes(Number(date.slice(8, 10)))
  const [year, month, day] = date.split('-').map(Number)
  const weekday = new Date(year, month - 1, day).getDay() || 7
  return settings.weeklyRestDays.includes(weekday)
}

onShow(() => {
  void (async () => {
    await Promise.all([configurationStore.load(), store.fetchReservations().catch(() => {})])
    syncDateSelection()
    await loadOptions()
  })()
})

function syncDateSelection() {
  const availableDateOptions = dateOptions.value.filter(date => !date.closed)
  const allowedDates = new Set(availableDateOptions.map(date => date.value))
  let dates = selectedDates.value.filter(date => allowedDates.has(date))
  if (activeReservationSettings.value.dateMode === 'SINGLE_DATE') dates = dates.slice(0, 1)
  selectedDates.value = dates.length ? dates : availableDateOptions[0] ? [availableDateOptions[0].value] : []
}

async function loadOptions() {
  const requestId = ++optionsRequest
  if (!selectedDates.value.length) {
    timeOptions.value = []
    time.value = ''
    loadingOptions.value = false
    return
  }
  loadingOptions.value = true
  optionsError.value = ''
  try {
    const response = await reservationApi.options(type.value, [...selectedDates.value])
    if (requestId !== optionsRequest) return
    serviceTypes.value = response.services
    reservationOpen.value = response.reservationOpen
    if (!response.services.some(service => service.name === type.value)) {
      type.value = response.services[0]?.name ?? ''
      if (type.value) {
        await loadOptions()
        return
      }
    }
    timeOptions.value = response.slots
    const selected = response.slots.find(slot => slot.time === time.value && slot.available && slot.remaining > 0)
    time.value = selected?.time ?? response.slots.find(slot => slot.available && slot.remaining > 0)?.time ?? ''
  }
  catch (error) {
    if (requestId === optionsRequest) {
      optionsError.value = error instanceof Error ? error.message : '可预约时段加载失败，请稍后重试。'
      timeOptions.value = []
      time.value = ''
    }
  }
  finally {
    if (requestId === optionsRequest) loadingOptions.value = false
  }
}

function toggleDate(date: string) {
  if (isRestDay(date)) return
  if (activeReservationSettings.value.dateMode === 'SINGLE_DATE') {
    selectedDates.value = [date]
  }
  else {
    if (!selectedDates.value.includes(date) && selectedDates.value.length >= 31) {
      uni.showToast({ title: '一次最多选择 31 个预约日期', icon: 'none' })
      return
    }
    selectedDates.value = selectedDates.value.includes(date)
      ? selectedDates.value.filter(item => item !== date)
      : [...selectedDates.value, date]
  }
  void loadOptions()
}

function selectService(service: ReservationServiceOption) {
  type.value = service.name
  syncDateSelection()
  void loadOptions()
}

async function reserve() {
  if (submitting.value) return
  if (loadingOptions.value) {
    uni.showToast({ title: '正在加载预约时段，请稍候', icon: 'none' })
    return
  }
  if (!reservationOpen.value) {
    uni.showToast({ title: '预约服务暂未开放', icon: 'none' })
    return
  }
  if (!selectedDates.value.length) {
    uni.showToast({ title: '请至少选择一个日期', icon: 'none' })
    return
  }
  if (!selectedSlot.value) {
    uni.showToast({ title: '请选择可预约的时间区间', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    const created = await store.addReservations(type.value, selectedSlot.value.time, [...selectedDates.value])
    uni.showToast({ title: created.length > 1 ? `已预约 ${created.length} 个日期` : '预约成功', icon: 'success' })
    setTimeout(() => uni.redirectTo({ url: '/pages/me/me' }), 500)
  }
  catch (error) {
    uni.showToast({ title: error instanceof Error ? error.message : '预约提交失败，请稍后重试', icon: 'none' })
    await loadOptions()
  }
  finally {
    submitting.value = false
  }
}
</script>

<template>
  <MiniShell title="服务预约" subtitle="选择服务与合适的时间" active-tab="reserve" show-nav>
    <view class="service-grid"><view v-for="service in serviceTypes" :key="service.id" class="service-card surface" :class="{ selected: type === service.name }" @click="selectService(service)"><text class="service-icon">{{ service.id === 'haircut' ? '✂️' : '◉' }}</text><text class="service-name">{{ service.name }}</text><text class="service-desc">{{ service.description }}</text></view></view>
    <view class="date-heading"><text class="section-title">预约日期</text><text class="day-only">{{ dateModeHint }}</text></view>
    <view class="date-grid"><view v-for="date in dateOptions" :key="date.value" class="date-choice" :class="{ selected: selectedDates.includes(date.value), closed: date.closed }" role="button" :aria-pressed="selectedDates.includes(date.value)" :aria-disabled="date.closed" @click="!date.closed && toggleDate(date.value)"><text class="date-weekday">{{ date.weekDay }}</text><text class="date-day">{{ date.label }}</text><text v-if="date.closed" class="date-rest">休息</text></view></view>
    <view class="section-title">可预约时间区间</view>
    <view v-if="!selectedDates.length" class="availability-note surface">当前显示的日期均为该服务休息日，暂时没有可选日期。</view>
    <view v-else-if="loadingOptions" class="availability-note surface">正在查询预约时段…</view>
    <view v-else-if="optionsError" class="availability-note surface">{{ optionsError }}</view>
    <view v-else-if="!reservationOpen" class="availability-note surface">预约服务暂未开放</view>
    <view v-else>
      <view v-if="!hasAvailableSlot" class="availability-note surface">所选日期当前没有可预约时段，以下显示已配置区间。</view>
      <view v-if="timeOptions.length" class="slot-grid"><view v-for="slot in timeOptions" :key="slot.time" class="slot" :class="{ active: time === slot.time, unavailable: !slot.available || slot.remaining <= 0 }" role="button" :aria-pressed="time === slot.time" :aria-disabled="!slot.available || slot.remaining <= 0" @click="slot.available && slot.remaining > 0 && (time = slot.time)"><text>{{ slot.time }}</text><text class="slot-left">{{ slot.available && slot.remaining > 0 ? `余 ${slot.remaining} 位` : '暂不可约' }}</text></view></view>
      <view v-else class="availability-note surface">当前未配置预约时间区间。</view>
    </view>
    <view class="tip surface"><text class="tip-icon">i</text><text>预约成功后请按时到场，如需取消请提前联系服务点。</text></view>
    <view v-if="store.reservations.length" class="existing"><text class="section-title">我的近期预约</text><view v-for="reservation in store.reservations.slice(0, 2)" :key="reservation.id" class="existing-row surface"><text>{{ reservation.type }}</text><text>{{ reservation.date }} {{ reservation.time }}</text><text class="status">{{ reservation.status }}</text></view></view>
    <template #footer>
      <view class="reservation-footer">
        <button
          class="reservation-submit"
          :disabled="!canSubmit"
          :style="{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            width: '100%',
            minHeight: '88rpx',
            margin: '0',
            padding: '0 24rpx',
            border: '0',
            borderRadius: '24rpx',
            backgroundColor: '#da5415',
            color: '#fff',
            fontSize: '28rpx',
            fontWeight: '700',
            lineHeight: '1.4',
            opacity: canSubmit ? '1' : '.6',
          }"
          hover-class="reservation-submit-hover"
          @click="reserve"
        >{{ submitLabel }}</button>
      </view>
    </template>
  </MiniShell>
</template>

<style lang="scss" scoped>
.service-grid { display:flex; gap:16rpx; }.service-card { display:flex; flex:1; flex-direction:column; padding:20rpx; border:2rpx solid transparent; }.service-card.selected { border-color:#da5415; background:#fff9f3; }.service-icon { font-size:43rpx; }.service-name { margin-top:9rpx; font-size:23rpx; font-weight:700; }.service-desc { margin-top:5rpx; color:#847468; font-size:17rpx; }.section-title { display:block; margin:28rpx 0 15rpx; font-size:25rpx; font-weight:700; }.date-heading { display:flex; align-items:center; justify-content:space-between; gap:10rpx; margin-top:28rpx; }.date-heading .section-title { margin:0 0 15rpx; }.day-only { margin-bottom:15rpx; color:#b5491c; font-size:17rpx; }.date-grid { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:10rpx; }.date-choice { display:flex; min-height:82rpx; flex-direction:column; align-items:center; justify-content:center; gap:5rpx; border:1rpx solid #ede5dd; border-radius:14rpx; background:#fff; }.date-choice.selected { border-color:var(--canteen-primary); background:#fff2e4; color:var(--canteen-primary); }.date-choice.closed { border-color:#f1ece8; background:#faf9f7; color:#aaa098; }.date-weekday { font-size:16rpx; }.date-day { font-size:19rpx; font-weight:650; }.date-rest { color:#9d8b7d; font-size:15rpx; }.slot-grid { display:grid; grid-template-columns:1fr 1fr; gap:12rpx; }.slot { display:flex; justify-content:space-between; gap:8rpx; padding:16rpx 14rpx; border:1rpx solid #ede5dd; border-radius:16rpx; background:#fff; font-size:18rpx; }.slot.active { border-color:var(--canteen-primary); color:var(--canteen-primary); background:#fff2e4; }.slot-left { color:#9d8b7d; font-size:16rpx; }.slot.unavailable { opacity:.45; }.tip { display:flex; align-items:center; gap:12rpx; margin-top:22rpx; padding:17rpx; color:#776359; font-size:18rpx; }.tip-icon { display:flex; align-items:center; justify-content:center; width:30rpx; height:30rpx; flex:none; border-radius:50%; background:#fff2e4; color:#b5491c; }.reservation-footer { padding:14rpx 32rpx; border-top:1rpx solid #f5eee7; background:#fff; box-shadow:0 -8rpx 24rpx rgba(91,58,39,.06); }.reservation-submit { display:flex; align-items:center; justify-content:center; width:100%; min-height:88rpx; margin:0; padding:0 24rpx; border:0; border-radius:24rpx; background:#da5415; color:#fff; font-size:28rpx; font-weight:700; line-height:1.4; }.reservation-submit::after { border:0; }.reservation-submit-hover { background:#913f27; }.existing-row { display:flex; justify-content:space-between; gap:8rpx; margin-bottom:10rpx; padding:15rpx; font-size:18rpx; }.status { color:#71804f; }.availability-note { margin-top:8rpx; padding:20rpx; color:#776359; text-align:center; font-size:19rpx; }
</style>
