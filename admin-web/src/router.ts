import { createRouter, createWebHashHistory } from 'vue-router'
import AdminLayout from './layouts/AdminLayout.vue'
import Dashboard from './pages/Dashboard.vue'
import Orders from './pages/Orders.vue'
import Products from './pages/Products.vue'
import WeeklyMenu from './pages/WeeklyMenu.vue'
import Reservations from './pages/Reservations.vue'
import UserManagement from './pages/UserManagement.vue'
import Messages from './pages/Messages.vue'
import DataSettings from './pages/DataSettings.vue'
import OperationLogs from './pages/OperationLogs.vue'
import Login from './pages/Login.vue'
import { loadCurrentAdmin } from './api'

export const navigation = [
  { label: '运营总览', icon: '◫', path: '/' },
  { label: '预点订单', icon: '▤', path: '/orders' },
  { label: '菜品管理', icon: '◉', path: '/products' },
  { label: '每周菜单', icon: '▦', path: '/weekly-menu' },
  { label: '预约管理', icon: '◷', path: '/reservations' },
  { label: '用户管理', icon: '♙', path: '/users' },
  { label: '公告与反馈', icon: '✉', path: '/messages' },
  { label: '点餐与预约设置', icon: '⚙', path: '/settings' },
  { label: '操作日志', icon: '◷', path: '/operation-logs' },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/login', name: 'login', component: Login, meta: { title: '登录 · 悦管家' } },
    {
      path: '/',
      component: AdminLayout,
      children: [
        { path: '', component: Dashboard, meta: { title: '运营总览', crumb: '工作台 / 运营总览' } },
        { path: 'orders', component: Orders, meta: { title: '预点订单', crumb: '订单中心 / 预点订单' } },
        { path: 'products', component: Products, meta: { title: '菜品管理', crumb: '菜单管理 / 菜品管理' } },
        { path: 'weekly-menu', component: WeeklyMenu, meta: { title: '每周菜单', crumb: '菜单管理 / 每周菜单' } },
        { path: 'reservations', component: Reservations, meta: { title: '预约管理', crumb: '服务运营 / 预约管理' } },
        { path: 'users', component: UserManagement, meta: { title: '用户管理', crumb: '用户管理 / 用户列表' } },
        { path: 'dictionaries', redirect: '/settings' },
        { path: 'whitelist', redirect: '/users' },
        { path: 'messages', component: Messages, meta: { title: '公告与反馈', crumb: '内容中心 / 公告与反馈' } },
        { path: 'settings', component: DataSettings, meta: { title: '系统设置', crumb: '系统管理 / 点餐与预约设置' } },
        { path: 'system-config', redirect: '/settings' },
        { path: 'operation-logs', component: OperationLogs, meta: { title: '操作日志', crumb: '系统管理 / 操作日志' } },
      ],
    },
  ],
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async to => {
  const admin = await loadCurrentAdmin()
  if (to.name === 'login') {
    if (!admin) return true
    const target = typeof to.query.redirect === 'string' ? to.query.redirect : '/'
    return target === '/login' ? '/' : target
  }
  if (!admin) return { name: 'login', query: { redirect: to.fullPath } }
  return true
})

export default router
