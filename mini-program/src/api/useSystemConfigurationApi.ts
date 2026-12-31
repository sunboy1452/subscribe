import { http } from 'uview-pro'

export type MenuSaleMode = 'WEEKLY' | 'MONTHLY_DATE'
export type ReservationDateMode = 'SINGLE_DATE' | 'MULTIPLE_DATES'
export type ReservationAvailabilityBoundary = 'START_AFTER' | 'END_BEFORE'
export type ReservationRestDayMode = 'WEEKLY' | 'MONTHLY_DATE'
export type MealPeriod = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'LATE_NIGHT'
export type OrderCancellationMode = 'ANYTIME' | 'WITHIN_MINUTES' | 'NEVER'

export interface MealTimeRange {
  startTime: string
  endTime: string
}

export interface ReservationTimeRange {
  startTime: string
  endTime: string
  capacity: number
}

export type ReservationServiceId = 'haircut' | 'wash'
export type ReservationTimeRangesByService = Record<ReservationServiceId, ReservationTimeRange[]>

export interface ReservationServiceSettings {
  dateMode: ReservationDateMode
  dayCount: number
  availabilityBoundary: ReservationAvailabilityBoundary
  availabilityMinutes: number
  autoComplete: boolean
  restDayMode: ReservationRestDayMode
  weeklyRestDays: number[]
  monthlyRestDays: number[]
}

export type ReservationSettingsByService = Record<ReservationServiceId, ReservationServiceSettings>

export interface SystemConfiguration {
  menuSaleMode: MenuSaleMode
  reservationDateMode: ReservationDateMode
  reservationTimeRanges: ReservationTimeRange[]
  reservationTimeRangesByService: ReservationTimeRangesByService
  reservationSettingsByService: ReservationSettingsByService
  reservationOpen: boolean
  reservationDayCount: number
  reservationAvailabilityBoundary: ReservationAvailabilityBoundary
  reservationAvailabilityMinutes: number
  reservationAutoComplete: boolean
  mealPeriods: Record<MealPeriod, MealTimeRange | null>
  onlineOrderingEnabled: boolean
  orderCancellationMode: OrderCancellationMode
  orderCancellationWindowMinutes: number
  perUserProductLimit: number
  perOrderProductLimit: number
}

interface ApiEnvelope<T> {
  data: T
}

export const defaultSystemConfiguration: SystemConfiguration = {
  menuSaleMode: 'WEEKLY',
  reservationDateMode: 'SINGLE_DATE',
  reservationTimeRanges: [
    { startTime: '08:00', endTime: '12:00', capacity: 12 },
    { startTime: '13:00', endTime: '18:00', capacity: 12 },
  ],
  reservationTimeRangesByService: {
    haircut: [
      { startTime: '08:00', endTime: '12:00', capacity: 12 },
      { startTime: '13:00', endTime: '18:00', capacity: 12 },
    ],
    wash: [
      { startTime: '08:00', endTime: '12:00', capacity: 12 },
      { startTime: '13:00', endTime: '18:00', capacity: 12 },
    ],
  },
  reservationSettingsByService: {
    haircut: { dateMode: 'SINGLE_DATE', dayCount: 7, availabilityBoundary: 'END_BEFORE', availabilityMinutes: 0, autoComplete: false, restDayMode: 'WEEKLY', weeklyRestDays: [], monthlyRestDays: [] },
    wash: { dateMode: 'SINGLE_DATE', dayCount: 7, availabilityBoundary: 'END_BEFORE', availabilityMinutes: 0, autoComplete: false, restDayMode: 'WEEKLY', weeklyRestDays: [], monthlyRestDays: [] },
  },
  reservationOpen: true,
  reservationDayCount: 7,
  reservationAvailabilityBoundary: 'END_BEFORE',
  reservationAvailabilityMinutes: 0,
  reservationAutoComplete: false,
  onlineOrderingEnabled: true,
  orderCancellationMode: 'ANYTIME',
  orderCancellationWindowMinutes: 15,
  perUserProductLimit: 1,
  perOrderProductLimit: 1,
  mealPeriods: {
    BREAKFAST: null,
    LUNCH: { startTime: '11:00:00', endTime: '14:00:00' },
    DINNER: { startTime: '17:00:00', endTime: '20:00:00' },
    LATE_NIGHT: null,
  },
}

export async function fetchSystemConfiguration() {
  const response = await http.get<ApiEnvelope<SystemConfiguration>>('/api/system-config/public', {}, {
    meta: { loading: false, toast: false },
  })
  const configuration = response.data
  const normalizeRanges = (ranges?: ReservationTimeRange[]) => ranges?.length
    ? ranges.map(range => ({ startTime: range.startTime.slice(0, 5), endTime: range.endTime.slice(0, 5), capacity: Number.isInteger(range.capacity) && range.capacity >= 1 && range.capacity <= 999 ? range.capacity : 12 }))
    : defaultSystemConfiguration.reservationTimeRanges.map(range => ({ ...range }))
  const legacyRanges = normalizeRanges(configuration.reservationTimeRanges)
  const reservationTimeRangesByService: ReservationTimeRangesByService = {
    haircut: normalizeRanges(configuration.reservationTimeRangesByService?.haircut ?? legacyRanges),
    wash: normalizeRanges(configuration.reservationTimeRangesByService?.wash ?? legacyRanges),
  }
  const legacySettings: ReservationServiceSettings = {
    dateMode: configuration.reservationDateMode === 'MULTIPLE_DATES' ? 'MULTIPLE_DATES' : 'SINGLE_DATE',
    dayCount: Number.isInteger(configuration.reservationDayCount) && configuration.reservationDayCount >= 1 && configuration.reservationDayCount <= 31 ? configuration.reservationDayCount : 7,
    availabilityBoundary: configuration.reservationAvailabilityBoundary === 'START_AFTER' ? 'START_AFTER' : 'END_BEFORE',
    availabilityMinutes: Number.isInteger(configuration.reservationAvailabilityMinutes) && configuration.reservationAvailabilityMinutes >= 0 && configuration.reservationAvailabilityMinutes <= 999 ? configuration.reservationAvailabilityMinutes : 0,
    autoComplete: typeof configuration.reservationAutoComplete === 'boolean' ? configuration.reservationAutoComplete : false,
    restDayMode: 'WEEKLY',
    weeklyRestDays: [],
    monthlyRestDays: [],
  }
  const normalizeSettings = (settings?: ReservationServiceSettings): ReservationServiceSettings => ({
    dateMode: settings?.dateMode === 'MULTIPLE_DATES' ? 'MULTIPLE_DATES' : settings?.dateMode === 'SINGLE_DATE' ? 'SINGLE_DATE' : legacySettings.dateMode,
    dayCount: Number.isInteger(settings?.dayCount) && settings!.dayCount >= 1 && settings!.dayCount <= 31 ? settings!.dayCount : legacySettings.dayCount,
    availabilityBoundary: settings?.availabilityBoundary === 'START_AFTER' ? 'START_AFTER' : settings?.availabilityBoundary === 'END_BEFORE' ? 'END_BEFORE' : legacySettings.availabilityBoundary,
    availabilityMinutes: Number.isInteger(settings?.availabilityMinutes) && settings!.availabilityMinutes >= 0 && settings!.availabilityMinutes <= 999 ? settings!.availabilityMinutes : legacySettings.availabilityMinutes,
    autoComplete: typeof settings?.autoComplete === 'boolean' ? settings.autoComplete : legacySettings.autoComplete,
    restDayMode: settings?.restDayMode === 'MONTHLY_DATE' ? 'MONTHLY_DATE' : 'WEEKLY',
    weeklyRestDays: [...new Set((settings?.weeklyRestDays ?? []).filter(day => Number.isInteger(day) && day >= 1 && day <= 7))].sort((a, b) => a - b),
    monthlyRestDays: [...new Set((settings?.monthlyRestDays ?? []).filter(day => Number.isInteger(day) && day >= 1 && day <= 31))].sort((a, b) => a - b),
  })
  const reservationSettingsByService: ReservationSettingsByService = {
    haircut: normalizeSettings(configuration.reservationSettingsByService?.haircut),
    wash: normalizeSettings(configuration.reservationSettingsByService?.wash),
  }
  return {
    ...defaultSystemConfiguration,
    ...configuration,
    reservationTimeRanges: reservationTimeRangesByService.haircut.map(range => ({ ...range })),
    reservationTimeRangesByService,
    reservationSettingsByService,
    reservationDateMode: reservationSettingsByService.haircut.dateMode,
    reservationOpen: typeof configuration.reservationOpen === 'boolean' ? configuration.reservationOpen : true,
    reservationDayCount: reservationSettingsByService.haircut.dayCount,
    reservationAvailabilityBoundary: reservationSettingsByService.haircut.availabilityBoundary,
    reservationAvailabilityMinutes: reservationSettingsByService.haircut.availabilityMinutes,
    reservationAutoComplete: reservationSettingsByService.haircut.autoComplete,
    perUserProductLimit: Number.isInteger(configuration.perUserProductLimit) && configuration.perUserProductLimit >= 1 && configuration.perUserProductLimit <= 100 ? configuration.perUserProductLimit : 1,
    perOrderProductLimit: Number.isInteger(configuration.perOrderProductLimit) && configuration.perOrderProductLimit >= 1 && configuration.perOrderProductLimit <= 100 ? configuration.perOrderProductLimit : 1,
  }
}
