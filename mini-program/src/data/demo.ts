export interface MenuItem {
  id: number
  name: string
  description: string
  price: number
  stock: number
  category: string
  active?: boolean
  icon: string
  tone: string
  imageIndex: number
  imageUrl?: string | null
  tag?: string
}

export const menuItems: MenuItem[] = [
  { id: 1, name: '香菇滑鸡', description: '嫩鸡 · 香菇 · 招牌家常', price: 18, stock: 12, category: '热菜', icon: '🍲', tone: 'mint', imageIndex: 0, tag: '每人限 1 份' },
  { id: 2, name: '红烧肉', description: '慢火炖煮 · 肥瘦适中', price: 22, stock: 8, category: '热菜', icon: '🥘', tone: 'peach', imageIndex: 3, tag: '每人限 1 份' },
  { id: 3, name: '蒜蓉西兰花', description: '清爽 · 蒜香 · 当日现做', price: 10, stock: 20, category: '素菜', icon: '🥦', tone: 'leaf', imageIndex: 1, tag: '每人限 1 份' },
  { id: 4, name: '玉米排骨汤', description: '玉米 · 猪肋排 · 慢炖', price: 8, stock: 16, category: '汤品', icon: '🍵', tone: 'sun', imageIndex: 2, tag: '每人限 1 份' },
  { id: 5, name: '清炒时蔬', description: '时令蔬菜 · 清爽少油', price: 9, stock: 18, category: '素菜', icon: '🥬', tone: 'leaf', imageIndex: 4, tag: '每人限 1 份' },
  { id: 6, name: '番茄蛋汤', description: '番茄鲜甜 · 鸡蛋滑嫩', price: 7, stock: 14, category: '汤品', icon: '🍅', tone: 'sun', imageIndex: 5, tag: '每人限 1 份' },
  { id: 7, name: '紫菜蛋花汤', description: '紫菜 · 鸡蛋 · 清鲜暖胃', price: 8, stock: 16, category: '汤品', icon: '🍵', tone: 'sun', imageIndex: 6, tag: '每人限 1 份' },
]

export const todayMenus = {
  lunch: [1, 2, 3, 4],
  dinner: [2, 5, 6, 7],
}

export const categories = ['全部', '热菜', '素菜', '汤品']

export function getLocalDateString(date = new Date()) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export const weeklyMenu = [
  { day: '周一', date: '6/15', dishes: ['香菇滑鸡', '蒜蓉西兰花', '玉米排骨汤'] },
  { day: '周二', date: '6/16', dishes: ['红烧肉', '清炒时蔬', '番茄蛋汤'] },
  { day: '周三', date: '6/17', dishes: ['香菇滑鸡', '红烧肉', '紫菜蛋花汤'] },
]

export const announcements = [
  { title: '周五晚餐供应时间调整', content: '因设备维护，晚餐窗口将于 17:00 开始供应。', date: '今天 10:30', tone: 'peach' },
  { title: '本周菜单已更新', content: '欢迎查看本周菜品与预约时段。', date: '昨天 16:20', tone: 'mint' },
]

export const initialMessages = [
  { id: 1, type: '点餐提醒', title: '您的预定已备餐', content: '香菇滑鸡、红烧肉已备好，请于 12:30 前到窗口取餐。', date: '今天 11:24', unread: true },
  { id: 2, type: '预约提醒', title: '明日预约即将到时', content: '您的预约时间为明日 10:00，请按时到场。', date: '昨天 15:00', unread: true },
  { id: 3, type: '公告', title: '周五晚餐供应时间调整', content: '因设备维护，晚餐窗口将于 17:00 开始供应。', date: '12月16日', unread: false },
  { id: 4, type: '公告', title: '本周菜单已更新', content: '本周菜单现已发布，欢迎查看并提前预定。', date: '12月15日', unread: false },
]
