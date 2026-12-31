import type { MealTimeRange } from '@/api/useSystemConfigurationApi'

export interface PickupSlot {
  label: string
  endsAt: number
}

function toMinutes(value: string) {
  const [hour, minute] = value.split(':').map(Number)
  return hour * 60 + minute
}

function toClock(value: number) {
  const minuteOfDay = ((value % 1440) + 1440) % 1440
  return `${String(Math.floor(minuteOfDay / 60)).padStart(2, '0')}:${String(minuteOfDay % 60).padStart(2, '0')}`
}

export function isMealPeriodOpen(range: MealTimeRange | null | undefined, now = new Date()) {
  if (!range) return false
  const start = toMinutes(range.startTime)
  const end = toMinutes(range.endTime)
  const current = now.getHours() * 60 + now.getMinutes()
  return end > start
    ? current >= start && current < end
    : current >= start || current < end
}

export function buildPickupSlots(range: MealTimeRange | null | undefined, now = new Date()): PickupSlot[] {
  if (!range) return []

  const start = toMinutes(range.startTime)
  let end = toMinutes(range.endTime)
  if (end <= start) end += 1440

  const slotCount = Math.floor((end - start) / 30)
  const slots = slotCount
    ? Array.from({ length: slotCount }, (_, index) => ({ start: start + index * 30, end: start + (index + 1) * 30 }))
    : [{ start, end }]
  const currentMinutes = now.getHours() * 60 + now.getMinutes()
  const isOvernight = toMinutes(range.endTime) <= start
  const periodStartDate = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  if (isOvernight && currentMinutes < toMinutes(range.endTime))
    periodStartDate.setDate(periodStartDate.getDate() - 1)

  return slots
    .map((slot) => {
      const endDayOffset = Math.floor(slot.end / 1440)
      const endMinute = slot.end % 1440
      const endsAt = new Date(periodStartDate)
      endsAt.setDate(endsAt.getDate() + endDayOffset)
      endsAt.setHours(Math.floor(endMinute / 60), endMinute % 60, 0, 0)
      return { label: `${toClock(slot.start)}—${toClock(slot.end)}`, endsAt: endsAt.getTime() }
    })
    .filter(slot => slot.endsAt > now.getTime())
}

export function formatMoney(value: number) {
  const cents = Math.round((Number(value) + Number.EPSILON) * 100)
  return (cents / 100).toFixed(2)
}

export function formatItemTotal(unitPrice: number, quantity: number) {
  const cents = Math.round((Number(unitPrice) + Number.EPSILON) * 100) * quantity
  return (cents / 100).toFixed(2)
}
