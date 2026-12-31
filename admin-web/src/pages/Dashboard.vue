<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { reservations } from '@/data'
import { orderApi, productApi, type OrderPage, type OrderRecord, type Product } from '@/api'

const menuCount = ref(0)
const topProducts = ref<Product[]>([])
const recentOrders = ref<OrderRecord[]>([])
const orderMeta = ref<OrderPage['meta']>({ page: 1, pageSize: 5, total: 0, totalPages: 0, todayCount: 0, pendingCount: 0, preparingCount: 0, readyCount: 0, todayRevenue: 0 })
const chart = [38, 58, 47, 72, 62, 88, 69, 95, 76, 60, 83, 68]
onMounted(async () => {
  const [productResult, orderResult] = await Promise.allSettled([
    productApi.list({ page: 1, pageSize: 100 }),
    orderApi.list({ date: new Date().toLocaleDateString('sv-SE'), page: 1, pageSize: 5 }),
  ])
  if (productResult.status === 'fulfilled') {
    menuCount.value = productResult.value.meta.activeCount
    topProducts.value = [...productResult.value.data].sort((a, b) => b.sold - a.sold).slice(0, 5)
  }
  if (orderResult.status === 'fulfilled') {
    recentOrders.value = orderResult.value.data
    orderMeta.value = orderResult.value.meta
  }
})
const activities = [
  { text: '周经理发布了本周菜单', time: '10:32' },
  { text: '订单 C20251218-0918 已提交', time: '11:18' },
  { text: '林同学完成服务预约', time: '09:46' },
  { text: '香菇滑鸡库存更新为 12 份', time: '09:20' },
]
function orderTagType(status: string): 'success' | 'warning' | 'primary' | 'info' {
  return status === 'COMPLETED' || status === 'READY' ? 'success' : status === 'PENDING' ? 'warning' : status === 'PREPARING' ? 'primary' : 'info'
}
function orderItemsLabel(items: OrderRecord['items']) {
  return items.map(item => `${item.name} ×${item.quantity}`).join('、')
}
</script>

<template>
  <div>
    <div class="page-heading"><div><h2>早上好，陈经理</h2><p>这里是食堂今日运营情况，祝你工作顺利。</p></div><el-button @click="$router.push('/settings')">⌁　导出今日数据</el-button></div>
    <div class="kpi-grid">
      <div class="kpi-card"><div class="kpi-top"><span>今日预点订单</span><span class="kpi-icon">▤</span></div><div class="kpi-value">{{ orderMeta.todayCount }}</div><div class="kpi-bottom">当天已提交订单</div></div>
      <div class="kpi-card"><div class="kpi-top"><span>今日预估营收</span><span class="kpi-icon">￥</span></div><div class="kpi-value">¥{{ Number(orderMeta.todayRevenue).toFixed(2) }}</div><div class="kpi-bottom">已提交未取消订单</div></div>
      <div class="kpi-card"><div class="kpi-top"><span>待处理订单</span><span class="kpi-icon" style="background:#fff3e7;color:#bc8249">◷</span></div><div class="kpi-value">{{ orderMeta.pendingCount + orderMeta.preparingCount }}</div><div class="kpi-bottom"><span class="trend-down">● 需及时处理</span><span>等待备餐或正在备餐</span></div></div>
      <div class="kpi-card"><div class="kpi-top"><span>在售菜品 / 预约</span><span class="kpi-icon" style="background:#edf3f8;color:#6e91a4">◈</span></div><div class="kpi-value">{{ menuCount }} <span style="font-size:14px;color:#93a198;font-weight:400">/ {{ reservations.length }}</span></div><div class="kpi-bottom"><span>在售菜品</span><span>·</span><span>{{ reservations.filter(item => item.status === '待服务').length }} 项待服务预约</span></div></div>
    </div>
    <div class="dashboard-grid">
      <section class="panel chart-panel"><div class="panel-title"><div><h3>订单与营收趋势</h3><span class="row-secondary">本周食堂运营表现</span></div><div class="toolbar" style="margin:0"><el-select model-value="近 7 天" style="width: 120px"><el-option label="近 7 天" value="近 7 天" /><el-option label="近 30 天" value="近 30 天" /></el-select><div class="chart-legend"><span><i class="legend-dot" />订单数</span><span><i class="legend-dot alt" />营收</span></div></div></div><div class="chart"><div v-for="(height, index) in chart" :key="index" class="chart-group"><i class="chart-bar" :style="{ height: `${height}%` }" /><i class="chart-bar alt" :style="{ height: `${Math.max(18, height - 22)}%` }" /></div><div class="chart-axis"><span>周一</span><span>周二</span><span>周三</span><span>周四</span><span>周五</span><span>周六</span><span>周日</span></div></div></section>
      <section class="panel"><div class="panel-title"><div><h3>热销菜品排行</h3><span class="row-secondary">今日下单数量</span></div><RouterLink to="/products">菜品管理 →</RouterLink></div><div class="top-foods"><div v-for="(product, index) in topProducts" :key="product.id" class="food-rank"><span class="rank-num" :class="{ gold: index < 3 }">{{ index + 1 }}</span><span class="food-rank-name">{{ product.name }}</span><div class="rank-track"><div class="rank-fill" :style="{ width: `${Math.min(100, product.sold)}%` }" /></div><span class="food-rank-count">{{ product.sold }} 份</span></div></div></section>
    </div>
    <div class="dashboard-lower">
      <section class="panel"><div class="panel-title"><h3>最新预点订单</h3><RouterLink to="/orders">查看全部 →</RouterLink></div><el-table :data="recentOrders" empty-text="今天还没有订单" style="width: 100%"><el-table-column label="订单编号 / 用户" min-width="190"><template #default="{ row }"><span class="row-primary">{{ row.id }}</span><span class="row-secondary">{{ row.employee }}</span></template></el-table-column><el-table-column label="菜品" min-width="150"><template #default="{ row }">{{ orderItemsLabel(row.items) }}</template></el-table-column><el-table-column prop="pickupTime" label="取餐时间" width="130" /><el-table-column label="金额" width="100"><template #default="{ row }">¥{{ Number(row.total).toFixed(2) }}</template></el-table-column><el-table-column label="状态" width="110"><template #default="{ row }"><el-tag :type="orderTagType(row.status)">{{ row.status === 'PENDING' ? '待备餐' : row.status === 'PREPARING' ? '备餐中' : row.status === 'READY' ? '已备好' : row.status === 'COMPLETED' ? '已完成' : '已取消' }}</el-tag></template></el-table-column></el-table></section>
      <section class="panel"><div class="panel-title"><h3>运营动态</h3><a href="/messages">查看公告 →</a></div><div class="activity-list"><div v-for="item in activities" :key="item.text" class="activity-item"><i class="activity-marker" /><div class="activity-copy">{{ item.text }}</div><span class="activity-time">{{ item.time }}</span></div></div><div class="notice-line"><span class="notice-tag">公告</span><span class="notice-text">周五晚餐供应时间调整，请留意最新安排。</span><span class="notice-date">10:30</span></div></section>
    </div>
  </div>
</template>
