import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { useReservationApi, type ReservationRecord } from '@/api/useReservationApi'
import { useOrderApi, type OrderCancellationSource, type OrderRecord, type ServerOrderStatus } from '@/api/useOrderApi'
import type { MealPeriod } from '@/api/useSystemConfigurationApi'
import { useMenuStore } from '@/stores/menu'
import { useSystemConfigurationStore } from '@/stores/systemConfiguration'

export type OrderStatus = '待备餐' | '备餐中' | '已备餐' | '已完成' | '已取消'

export interface FoodOrder {
  id: string
  createdAt: string
  createdAtInstant: string
  date: string
  mealPeriod: MealPeriod
  pickupTime: string
  items: { id: number; name: string; quantity: number; price: number }[]
  total: number
  status: OrderStatus
  note: string
  cancellationNote: string
  cancellationSource: OrderCancellationSource | null
  canCancel: boolean
}

export interface LocalReservation {
  id: string
  type: string
  date: string
  time: string
  status: '待服务' | '已完成' | '已取消'
}

export const useOrderStore = defineStore('canteen-orders', () => {
  const cart = ref<Record<number, number>>({})
  const cartByMealPeriod = ref<Partial<Record<MealPeriod, Record<number, number>>>>({})
  const reservationApi = useReservationApi()
  const orderApi = useOrderApi()
  const menuStore = useMenuStore()
  const configurationStore = useSystemConfigurationStore()
  const selectedMealPeriod = ref<MealPeriod>('LUNCH')
  const orders = ref<FoodOrder[]>([])
  const reservations = ref<LocalReservation[]>([])

  const cartItems = computed(() => menuStore.items
    .filter(item => cart.value[item.id])
    .map(item => ({ id: item.id, name: item.name, price: item.price, quantity: cart.value[item.id] })))
  const cartCount = computed(() => cartItems.value.reduce((count, item) => count + item.quantity, 0))
  const cartTotalCents = computed(() => cartItems.value.reduce((sum, item) => sum + Math.round(item.price * 100) * item.quantity, 0))
  const cartTotal = computed(() => cartTotalCents.value / 100)

  function quantityFor(id: number) {
    return cart.value[id] ?? 0
  }

  function localDateString(date = new Date()) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
  }

  function orderedQuantityFor(id: number) {
    const orderDate = menuStore.date || localDateString()
    return orders.value
      .filter(order => order.date === orderDate && order.status !== '已取消')
      .reduce((total, order) => total + order.items.filter(item => item.id === id).reduce((sum, item) => sum + item.quantity, 0), 0)
  }

  function remainingForUser(id: number) {
    return Math.max(0, configurationStore.configuration.perUserProductLimit - orderedQuantityFor(id))
  }

  function maxQuantityFor(id: number) {
    const product = menuStore.items.find(item => item.id === id)
    if (!product || product.active === false || product.stock <= 0) return 0
    return Math.max(0, Math.min(
      configurationStore.configuration.perOrderProductLimit,
      remainingForUser(id),
      product.stock,
    ))
  }

  function addToCart(id: number) {
    const product = menuStore.items.find(item => item.id === id)
    if (!product || product.active === false || product.stock <= 0)
      return
    if (quantityFor(id) >= maxQuantityFor(id))
      return
    cart.value[id] = quantityFor(id) + 1
    cartByMealPeriod.value[selectedMealPeriod.value] = { ...cart.value }
  }

  function removeFromCart(id: number) {
    const quantity = quantityFor(id)
    if (quantity <= 1) delete cart.value[id]
    else cart.value[id] = quantity - 1
    cartByMealPeriod.value[selectedMealPeriod.value] = { ...cart.value }
  }

  function reconcileCart() {
    Object.keys(cart.value).forEach(key => {
      const id = Number(key)
      const allowed = maxQuantityFor(id)
      if (allowed <= 0) delete cart.value[id]
      else if (cart.value[id] > allowed) cart.value[id] = allowed
    })
    cartByMealPeriod.value[selectedMealPeriod.value] = { ...cart.value }
  }

  function cartCountFor(period: MealPeriod) {
    const items = period === selectedMealPeriod.value ? cart.value : cartByMealPeriod.value[period] ?? {}
    return Object.values(items).reduce((total, quantity) => total + quantity, 0)
  }

  function mapOrderStatus(status: ServerOrderStatus): OrderStatus {
    return status === 'PENDING' ? '待备餐' : status === 'PREPARING' ? '备餐中' : status === 'READY' ? '已备餐' : status === 'COMPLETED' ? '已完成' : '已取消'
  }

  function toFoodOrder(record: OrderRecord): FoodOrder {
    return {
      id: record.id,
      createdAt: `${record.date} · ${mealLabel(record.mealPeriod)}`,
      createdAtInstant: record.createdAt,
      date: record.date,
      mealPeriod: record.mealPeriod,
      pickupTime: record.pickupTime,
      items: record.items.map(item => ({ id: item.productId, name: item.name, quantity: item.quantity, price: item.price })),
      total: record.total,
      status: mapOrderStatus(record.status),
      note: record.note ?? '',
      cancellationNote: record.cancellationNote ?? '',
      cancellationSource: record.cancellationSource ?? null,
      canCancel: record.canCancel,
    }
  }

  async function submitOrder(note = '', pickupTime = '') {
    if (!cartItems.value.length)
      return null
    const input = {
      date: menuStore.date || localDateString(),
      mealPeriod: selectedMealPeriod.value,
      pickupTime,
      note,
      items: cartItems.value.map(item => ({ productId: item.id, quantity: item.quantity })),
    }
    const fingerprint = JSON.stringify(input)
    const storageKey = 'canteen-pending-order-submission'
    const saved = uni.getStorageSync(storageKey) as { fingerprint?: string; clientRequestId?: string } | undefined
    let clientRequestId: string
    if (saved && saved.fingerprint === fingerprint && typeof saved.clientRequestId === 'string') {
      clientRequestId = saved.clientRequestId
    } else {
      clientRequestId = `${Date.now().toString(36)}-${Math.random().toString(36).slice(2)}-${Math.random().toString(36).slice(2)}`
    }
    uni.setStorageSync(storageKey, { fingerprint, clientRequestId })
    const order = toFoodOrder(await orderApi.create({ ...input, clientRequestId }))
    try { uni.removeStorageSync(storageKey) } catch {}
    orders.value.unshift(order)
    cart.value = {}
    cartByMealPeriod.value[selectedMealPeriod.value] = {}
    return order
  }

  function mealLabel(period: MealPeriod) {
    return period === 'BREAKFAST' ? '早餐' : period === 'LUNCH' ? '中餐' : period === 'DINNER' ? '晚餐' : '夜宵'
  }

  function setMealPeriod(period: MealPeriod) {
    if (selectedMealPeriod.value === period) return
    cartByMealPeriod.value[selectedMealPeriod.value] = { ...cart.value }
    selectedMealPeriod.value = period
    cart.value = { ...(cartByMealPeriod.value[period] ?? {}) }
  }

  function mapReservation(record: ReservationRecord): LocalReservation {
    return {
      id: record.id,
      type: record.service,
      date: record.date,
      time: record.time,
      status: record.status === 'COMPLETED' ? '已完成' : record.status === 'CANCELLED' ? '已取消' : '待服务',
    }
  }

  async function fetchReservations() {
    const records = await reservationApi.listMine()
    reservations.value = records.map(mapReservation)
  }

  async function fetchOrders() {
    orders.value = (await orderApi.listMine()).map(toFoodOrder)
  }

  async function fetchWorkbenchOrders() {
    orders.value = (await orderApi.listWorkbench()).map(toFoodOrder)
  }

  async function addReservations(type: string, time: string, dates: string[]) {
    const request = { service: type, dates: [...dates], time }
    const fingerprint = JSON.stringify(request)
    const storageKey = 'canteen-pending-reservation-submission'
    const saved = uni.getStorageSync(storageKey) as { fingerprint?: string; clientRequestId?: string } | undefined
    const clientRequestId = saved && saved.fingerprint === fingerprint && typeof saved.clientRequestId === 'string'
      ? saved.clientRequestId
      : `${Date.now().toString(36)}-${Math.random().toString(36).slice(2)}-${Math.random().toString(36).slice(2)}`
    uni.setStorageSync(storageKey, { fingerprint, clientRequestId })
    const created = (await reservationApi.create(type, dates, time, clientRequestId)).map(mapReservation)
    try { uni.removeStorageSync(storageKey) } catch {}
    reservations.value = [...created, ...reservations.value]
    return created
  }

  function serverStatus(status: OrderStatus): ServerOrderStatus {
    return status === '待备餐' ? 'PENDING' : status === '备餐中' ? 'PREPARING' : status === '已备餐' ? 'READY' : status === '已完成' ? 'COMPLETED' : 'CANCELLED'
  }

  async function updateOrderStatus(id: string, status: OrderStatus) {
    const record = await orderApi.updateStatus(id, serverStatus(status))
    const updated = toFoodOrder(record)
    const index = orders.value.findIndex(item => item.id === id)
    if (index >= 0) orders.value[index] = updated
    return updated
  }

  async function cancelOrder(id: string) {
    const updated = toFoodOrder(await orderApi.cancel(id))
    const index = orders.value.findIndex(item => item.id === id)
    if (index >= 0) orders.value[index] = updated
    return updated
  }

  return { cart, cartByMealPeriod, orders, reservations, selectedMealPeriod, cartCount, cartTotal, cartTotalCents, cartItems, cartCountFor, quantityFor, orderedQuantityFor, remainingForUser, maxQuantityFor, addToCart, removeFromCart, reconcileCart, submitOrder, setMealPeriod, addReservations, fetchReservations, fetchOrders, fetchWorkbenchOrders, updateOrderStatus, cancelOrder }
})
