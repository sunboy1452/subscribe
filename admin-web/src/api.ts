export interface AdminIdentity {
  id: string
  username: string
  displayName: string
  role: string
}

export type UserStatus = 'enabled' | 'disabled'
export type UserType = '普通用户' | '系统用户' | '订餐商户' | '预约商户'

export interface EmployeeUser {
  id: string
  name: string
  realName: string | null
  avatar: string | null
  gender: string | null
  email: string | null
  openId: string | null
  phone: string
  added: string
  status: UserStatus
  userType: UserType
  username: string | null
  protectedAccount: boolean
}

export interface UserPage {
  data: EmployeeUser[]
  meta: {
    page: number
    pageSize: number
    total: number
    totalPages: number
    enabled: number
    disabled: number
    ordinaryUsers: number
    systemUsers: number
    orderingMerchants: number
    reservationMerchants: number
  }
}

export interface DictionaryItem {
  id: string
  label: string
  value: string
  sortOrder: number
  enabled: boolean
  description: string | null
}

export interface SystemDictionary {
  id: string
  code: string
  name: string
  description: string | null
  enabled: boolean
  itemCount: number
  items: DictionaryItem[]
}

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
  weeklySaleDays: number[]
  monthlySaleDays: number[]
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

export type ReservationStatus = 'PENDING' | 'COMPLETED' | 'CANCELLED'

export interface ReservationRecord {
  id: string
  userId: string
  employee: string
  department: string
  service: string
  date: string
  time: string
  status: ReservationStatus
  createdAt: string
}

export interface ReservationPage {
  data: ReservationRecord[]
  meta: {
    page: number
    pageSize: number
    total: number
    totalPages: number
    todayCount: number
    pendingCount: number
    completedCount: number
    cancelledCount: number
    haircutCount: number
    carWashCount: number
    serviceTypes: string[]
  }
}

export interface Product {
  id: number
  name: string
  category: string
  description: string | null
  tag: string | null
  price: number
  stock: number
  sold: number
  active: boolean
  imageUrl: string | null
  updatedAt: string
}

export interface ProductTypeSetting {
  name: string
  imageUrl: string | null
  sortOrder: number
}

export interface ProductPage {
  data: Product[]
  meta: {
    page: number
    pageSize: number
    total: number
    totalPages: number
    totalCount: number
    activeCount: number
    lowStockCount: number
    soldCount: number
  }
}

export interface ProductBatchUpdateResult {
  updatedCount: number
  skippedCount: number
  offShelfCount: number
}

export type OrderStatus = 'PENDING' | 'PREPARING' | 'READY' | 'COMPLETED' | 'CANCELLED'
export type OrderCancellationSource = 'USER' | 'MERCHANT' | 'SYSTEM'

export interface OrderItem {
  id: number
  productId: number
  name: string
  price: number
  quantity: number
}

export interface OrderRecord {
  id: string
  userId: string
  employee: string
  department: string
  date: string
  mealPeriod: MealPeriod
  pickupTime: string
  note: string | null
  cancellationNote: string | null
  cancellationSource: OrderCancellationSource | null
  total: number
  status: OrderStatus
  createdAt: string
  items: OrderItem[]
  canCancel: boolean
}

export interface OrderPage {
  data: OrderRecord[]
  meta: {
    page: number
    pageSize: number
    total: number
    totalPages: number
    todayCount: number
    pendingCount: number
    preparingCount: number
    readyCount: number
    todayRevenue: number
  }
}

export interface MenuScheduleProduct {
  sortOrder: number
  product: Product
}

export interface MenuScheduleDay {
  saleDayKey: string
  mealPeriod: MealPeriod
  status: 'DRAFT' | 'PUBLISHED'
  updatedAt: string | null
  publishedAt: string | null
  items: MenuScheduleProduct[]
}

export interface MenuScheduleList {
  mode: MenuSaleMode
  days: MenuScheduleDay[]
}

export type AnnouncementStatus = 'DRAFT' | 'PUBLISHED' | 'OFFLINE'

export interface Announcement {
  id: number
  title: string
  type: string
  content: string
  status: AnnouncementStatus
  reads: number
  createdAt: string
  updatedAt: string
  publishedAt: string | null
}

export interface AnnouncementPage {
  data: Announcement[]
  meta: {
    page: number
    pageSize: number
    total: number
    totalPages: number
    published: number
    offline: number
    drafts: number
  }
}

export interface OperationLog {
  id: string
  method: string
  path: string
  statusCode: number
  durationMs: number
  actorId: string | null
  actorName: string | null
  userType: string | null
  requestInfo: string | null
  ipAddress: string
  userAgent: string | null
  createdAt: string
}

export interface OperationLogPage {
  data: OperationLog[]
  meta: {
    page: number
    pageSize: number
    total: number
    totalPages: number
    totalCalls: number
    success: number
    failed: number
  }
}

interface Envelope<T> {
  data: T
}

const requestTimeoutMs = 50_000
const tokenKey = 'yue-admin-token'
let currentAdmin: AdminIdentity | null = null
let currentAdminRequest: Promise<AdminIdentity | null> | null = null

export class ApiClientError extends Error {
  constructor(message: string, readonly status: number, readonly code?: string) {
    super(message)
    this.name = 'ApiClientError'
  }
}

function getToken() {
  return sessionStorage.getItem(tokenKey)
}

async function request<T>(path: string, init: RequestInit = {}, authenticated = true): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body !== undefined && !(init.body instanceof FormData)) headers.set('Content-Type', 'application/json')
  const token = getToken()
  if (authenticated && token) headers.set('Authorization', `Bearer ${token}`)

  const controller = new AbortController()
  const timeoutId = globalThis.setTimeout(() => controller.abort(), requestTimeoutMs)
  try {
    let response: Response
    try {
      response = await fetch(`/api${path}`, { ...init, headers, signal: controller.signal })
    } catch (error) {
      if (controller.signal.aborted || (error as { name?: string })?.name === 'AbortError') {
        throw new ApiClientError('请求超时（50 秒），请稍后重试。', 0, 'TIMEOUT')
      }
      throw new ApiClientError('无法连接后台服务，请确认 Java 后端已启动。', 0, 'NETWORK_ERROR')
    }

    if (response.status === 204) return undefined as T
    const payload = await response.json().catch((error: unknown) => {
      if (controller.signal.aborted || (error as { name?: string })?.name === 'AbortError') {
        throw new ApiClientError('请求超时（50 秒），请稍后重试。', 0, 'TIMEOUT')
      }
      return null
    }) as (Envelope<T> & { error?: { code?: string; message?: string } }) | null
    if (!response.ok) {
      throw new ApiClientError(payload?.error?.message || `请求失败（${response.status}）。`, response.status, payload?.error?.code)
    }
    return payload?.data as T
  } finally {
    globalThis.clearTimeout(timeoutId)
  }
}

export function saveAdminSession(token: string, admin?: AdminIdentity) {
  sessionStorage.setItem(tokenKey, token)
  currentAdmin = admin ?? null
  currentAdminRequest = null
}

export function clearAdminSession() {
  sessionStorage.removeItem(tokenKey)
  currentAdmin = null
  currentAdminRequest = null
}

export async function loadCurrentAdmin(): Promise<AdminIdentity | null> {
  if (!getToken()) {
    currentAdmin = null
    return null
  }
  if (currentAdmin) return currentAdmin
  if (!currentAdminRequest) {
    currentAdminRequest = request<AdminIdentity>('/auth/me')
      .then(result => {
        currentAdmin = result
        return currentAdmin
      })
      .catch(() => {
        clearAdminSession()
        return null
      })
      .finally(() => { currentAdminRequest = null })
  }
  return currentAdminRequest
}

export const authApi = {
  login(username: string, password: string) {
    return request<{ token: string; user: AdminIdentity }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }, false)
  },
  async currentUser() {
    const admin = await request<AdminIdentity>('/auth/me')
    currentAdmin = admin
    return admin
  },
  async logout() {
    try {
      await request<{ success: boolean }>('/auth/logout', { method: 'POST' })
    } finally {
      clearAdminSession()
    }
  },
}

export const userApi = {
  list(options: { keyword?: string; status?: UserStatus; userType?: UserType; page?: number; pageSize?: number } = {}) {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(options)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.size ? `?${params.toString()}` : ''
    return request<UserPage>(`/users${query}`)
  },
  create(user: Pick<EmployeeUser, 'name' | 'realName' | 'avatar' | 'gender' | 'email' | 'phone' | 'userType'> & { username?: string; password?: string }) {
    return request<EmployeeUser>('/users', { method: 'POST', body: JSON.stringify(user) })
  },
  update(id: string, user: Pick<EmployeeUser, 'name' | 'realName' | 'avatar' | 'gender' | 'email' | 'phone' | 'userType'> & { username?: string; password?: string }) {
    return request<EmployeeUser>(`/users/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(user) })
  },
  updateStatus(id: string, status: UserStatus) {
    return request<EmployeeUser>(`/users/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    })
  },
  remove(id: string) {
    return request<void>(`/users/${encodeURIComponent(id)}`, { method: 'DELETE' })
  },
}

export const dictionaryApi = {
  list() {
    return request<SystemDictionary[]>('/dictionaries')
  },
  create(dictionary: { code: string; name: string; description: string; enabled: boolean }) {
    return request<SystemDictionary>('/dictionaries', { method: 'POST', body: JSON.stringify(dictionary) })
  },
  update(id: string, dictionary: { name: string; description: string; enabled: boolean }) {
    return request<SystemDictionary>(`/dictionaries/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(dictionary) })
  },
  remove(id: string) {
    return request<void>(`/dictionaries/${encodeURIComponent(id)}`, { method: 'DELETE' })
  },
  createItem(dictionaryId: string, item: Omit<DictionaryItem, 'id'>) {
    return request<DictionaryItem>(`/dictionaries/${encodeURIComponent(dictionaryId)}/items`, { method: 'POST', body: JSON.stringify(item) })
  },
  updateItem(dictionaryId: string, itemId: string, item: Omit<DictionaryItem, 'id'>) {
    return request<DictionaryItem>(`/dictionaries/${encodeURIComponent(dictionaryId)}/items/${encodeURIComponent(itemId)}`, { method: 'PUT', body: JSON.stringify(item) })
  },
  removeItem(dictionaryId: string, itemId: string) {
    return request<void>(`/dictionaries/${encodeURIComponent(dictionaryId)}/items/${encodeURIComponent(itemId)}`, { method: 'DELETE' })
  },
}

export const systemConfigurationApi = {
  get() {
    return request<SystemConfiguration>('/system-config')
  },
  update(configuration: SystemConfiguration) {
    return request<SystemConfiguration>('/system-config', { method: 'PUT', body: JSON.stringify(configuration) })
  },
}

export const reservationApi = {
  list(options: { keyword?: string; status?: ReservationStatus; service?: string; date?: string; page?: number; pageSize?: number } = {}) {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(options)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.size ? `?${params.toString()}` : ''
    return request<ReservationPage>(`/reservations${query}`)
  },
  updateStatus(id: string, status: Exclude<ReservationStatus, 'PENDING'>) {
    return request<ReservationRecord>(`/reservations/${encodeURIComponent(id)}/status`, {
      method: 'PUT',
      body: JSON.stringify({ status }),
    })
  },
}

export const orderApi = {
  list(options: { keyword?: string; status?: OrderStatus; date?: string; page?: number; pageSize?: number } = {}) {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(options)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.size ? `?${params.toString()}` : ''
    return request<OrderPage>(`/orders${query}`)
  },
  updateStatus(id: string, status: OrderStatus) {
    return request<OrderRecord>(`/orders/${encodeURIComponent(id)}/status`, {
      method: 'PUT',
      body: JSON.stringify({ status }),
    })
  },
  cancelByAdmin(id: string, note: string) {
    return request<OrderRecord>(`/orders/${encodeURIComponent(id)}/cancel`, {
      method: 'PUT',
      body: JSON.stringify({ note }),
    })
  },
}

export const productApi = {
  list(options: { keyword?: string; category?: string; active?: boolean; stockFilter?: 'LOW' | 'OUT'; page?: number; pageSize?: number } = {}) {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(options)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.size ? `?${params.toString()}` : ''
    return request<ProductPage>(`/products${query}`)
  },
  get(id: number) {
    return request<Product>(`/products/${id}`)
  },
  uploadImage(file: File) {
    const formData = new FormData()
    formData.append('file', file)
    return request<{ imageUrl: string }>('/products/images', { method: 'POST', body: formData })
  },
  removeUnusedImage(imageUrl: string) {
    const fileName = imageUrl.match(/\/api\/products\/images\/([0-9a-fA-F-]{36}\.(?:png|jpg|webp))$/i)?.[1]
    if (!fileName) return Promise.resolve()
    return request<void>(`/products/images/${encodeURIComponent(fileName)}`, { method: 'DELETE' })
  },
  create(product: Pick<Product, 'name' | 'category' | 'description' | 'tag' | 'price' | 'stock' | 'imageUrl'> & { active?: boolean }) {
    return request<Product>('/products', { method: 'POST', body: JSON.stringify(product) })
  },
  update(id: number, product: Pick<Product, 'name' | 'category' | 'description' | 'tag' | 'price' | 'stock' | 'imageUrl'> & { active?: boolean }) {
    return request<Product>(`/products/${id}`, { method: 'PUT', body: JSON.stringify(product) })
  },
  updateStatus(id: number, active: boolean) {
    return request<Product>(`/products/${id}/status`, { method: 'PATCH', body: JSON.stringify({ active }) })
  },
  setAllStatus(active: boolean) {
    return request<ProductBatchUpdateResult>(`/products/${active ? 'on-shelf' : 'off-shelf'}`, { method: 'PATCH' })
  },
  updateBatchStatus(ids: number[], active: boolean) {
    return request<ProductBatchUpdateResult>('/products/batch/status', { method: 'PATCH', body: JSON.stringify({ ids, active }) })
  },
  updateBatchStock(ids: number[], stock: number) {
    return request<ProductBatchUpdateResult>('/products/batch/stock', { method: 'PATCH', body: JSON.stringify({ ids, stock }) })
  },
  remove(id: number) {
    return request<void>(`/products/${id}`, { method: 'DELETE' })
  },
}

export const productTypeApi = {
  list() {
    return request<ProductTypeSetting[]>('/system-config/product-types')
  },
  create(name: string) {
    return request<ProductTypeSetting>('/system-config/product-types', { method: 'POST', body: JSON.stringify({ name }) })
  },
  updateImage(name: string, imageUrl: string | null) {
    return request<ProductTypeSetting>(`/system-config/product-types/${encodeURIComponent(name)}/image`, {
      method: 'PATCH',
      body: JSON.stringify({ imageUrl }),
    })
  },
  remove(name: string) {
    return request<void>(`/system-config/product-types/${encodeURIComponent(name)}`, { method: 'DELETE' })
  },
}

export const menuApi = {
  list(mode: MenuSaleMode) {
    return request<MenuScheduleList>(`/menus?mode=${encodeURIComponent(mode)}`)
  },
  saveDraft(mode: MenuSaleMode, saleDayKey: string, mealPeriod: MealPeriod, productIds: number[]) {
    return request<MenuScheduleDay>(`/menus/${mode}/${encodeURIComponent(saleDayKey)}/${mealPeriod}`, {
      method: 'PUT',
      body: JSON.stringify({ productIds }),
    })
  },
  publish(mode: MenuSaleMode, saleDayKey: string, mealPeriod: MealPeriod) {
    return request<MenuScheduleDay>(`/menus/${mode}/${encodeURIComponent(saleDayKey)}/${mealPeriod}/publish`, { method: 'PUT' })
  },
  publishAll(mode: MenuSaleMode) {
    return request<MenuScheduleList>(`/menus/${mode}/publish-all`, { method: 'POST' })
  },
}

export const announcementApi = {
  list(options: { keyword?: string; type?: string; status?: AnnouncementStatus; page?: number; pageSize?: number } = {}) {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(options)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.size ? `?${params.toString()}` : ''
    return request<AnnouncementPage>(`/announcements${query}`)
  },
  get(id: number) {
    return request<Announcement>(`/announcements/${id}`)
  },
  create(announcement: Pick<Announcement, 'title' | 'type' | 'content' | 'status'>) {
    return request<Announcement>('/announcements', { method: 'POST', body: JSON.stringify(announcement) })
  },
  update(id: number, announcement: Pick<Announcement, 'title' | 'type' | 'content' | 'status'>) {
    return request<Announcement>(`/announcements/${id}`, { method: 'PUT', body: JSON.stringify(announcement) })
  },
  updateStatus(id: number, status: AnnouncementStatus) {
    return request<Announcement>(`/announcements/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
  },
  remove(id: number) {
    return request<void>(`/announcements/${id}`, { method: 'DELETE' })
  },
}

export const operationLogApi = {
  list(options: { keyword?: string; method?: string; success?: boolean; page?: number; pageSize?: number } = {}) {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(options)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.size ? `?${params.toString()}` : ''
    return request<OperationLogPage>(`/operation-logs${query}`)
  },
}
