import { reactive } from 'vue'

export type OrderStatus = '待备餐' | '备餐中' | '已备餐' | '已完成' | '已取消'
export interface AdminOrder {
  id: string
  employee: string
  department: string
  items: string
  quantity: number
  total: number
  pickup: string
  created: string
  status: OrderStatus
}
export const orders = reactive<AdminOrder[]>([
  { id: 'C20251218-0918', employee: '林同学', department: '产品研发部', items: '香菇滑鸡、红烧肉', quantity: 2, total: 40, pickup: '12:00—12:30', created: '11:18', status: '待备餐' },
  { id: 'C20251218-0916', employee: '周先生', department: '设计部', items: '香菇滑鸡、蒜蓉西兰花', quantity: 2, total: 28, pickup: '12:00—12:30', created: '11:12', status: '备餐中' },
  { id: 'C20251218-0912', employee: '许女士', department: '市场部', items: '红烧肉、玉米排骨汤', quantity: 2, total: 30, pickup: '12:30—13:00', created: '11:06', status: '已备餐' },
  { id: 'C20251218-0908', employee: '王同学', department: '财务部', items: '香菇滑鸡', quantity: 1, total: 18, pickup: '12:00—12:30', created: '10:58', status: '已完成' },
  { id: 'C20251218-0903', employee: '陈先生', department: '工程部', items: '蒜蓉西兰花、玉米排骨汤', quantity: 2, total: 18, pickup: '12:30—13:00', created: '10:45', status: '待备餐' },
  { id: 'C20251218-0859', employee: '赵女士', department: '行政部', items: '红烧肉', quantity: 1, total: 22, pickup: '12:00—12:30', created: '10:32', status: '已取消' },
  { id: 'C20251218-0851', employee: '吴同学', department: '产品研发部', items: '香菇滑鸡、红烧肉', quantity: 2, total: 40, pickup: '12:30—13:00', created: '10:21', status: '已完成' },
])

export interface Reservation {
  id: string
  employee: string
  department: string
  service: string
  date: string
  time: string
  status: '待服务' | '已完成' | '已取消'
}

export const reservations = reactive<Reservation[]>([
  { id: 'R20251218-018', employee: '林同学', department: '产品研发部', service: '理发预约', date: '2025-12-18', time: '10:00—10:30', status: '待服务' },
  { id: 'R20251218-017', employee: '周先生', department: '设计部', service: '洗车预约', date: '2025-12-18', time: '10:30—11:15', status: '待服务' },
  { id: 'R20251218-016', employee: '许女士', department: '市场部', service: '理发预约', date: '2025-12-18', time: '11:00—11:30', status: '已完成' },
  { id: 'R20251219-014', employee: '王同学', department: '财务部', service: '洗车预约', date: '2025-12-19', time: '14:00—14:45', status: '待服务' },
  { id: 'R20251219-012', employee: '赵女士', department: '行政部', service: '理发预约', date: '2025-12-19', time: '15:00—15:30', status: '待服务' },
])

export const notices = reactive([
  { id: 1, title: '周五晚餐供应时间调整', content: '因设备维护，晚餐窗口将于 17:00 开始供应。', type: '食堂公告', date: '2025-12-18 10:30', status: '已发布', reads: 236 },
  { id: 2, title: '本周菜单已更新', content: '本周菜单现已发布，欢迎查看并提前预定。', type: '菜单通知', date: '2025-12-17 16:20', status: '已发布', reads: 418 },
  { id: 3, title: '食堂满意度调查', content: '欢迎提交本周用餐体验与建议。', type: '意见征集', date: '2025-12-16 09:00', status: '草稿', reads: 0 },
])

export const feedback = reactive([
  { id: 'F1028', name: '匿名员工', type: '菜品建议', content: '希望可以增加少油少盐的菜品选项。', date: '今天 09:42', state: '待回复' },
  { id: 'F1026', name: '林同学', type: '服务反馈', content: '取餐窗口排队引导可以更清楚一些。', date: '昨天 16:18', state: '待回复' },
  { id: 'F1021', name: '周先生', type: '菜品建议', content: '本周的红烧肉很好吃，建议继续供应。', date: '12月16日 12:32', state: '已处理' },
])
