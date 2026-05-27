<template>
  <div class="dashboard">
    <!-- 页面标题 -->
    <div class="page-header">
      <div>
        <h2 class="page-title">数据大屏</h2>
        <p class="page-desc">物流配送实时监控总览</p>
      </div>
      <div class="header-actions">
        <el-button @click="loadAllData" :loading="loading">刷新数据</el-button>
      </div>
    </div>

    <!-- 筛选区 -->
    <div class="search-card">
      <el-form :model="filterForm" inline>
        <el-form-item label="区域">
          <el-select v-model="filterForm.region" placeholder="全部区域" clearable style="width: 140px;">
            <el-option label="全部区域" value="" />
            <el-option label="华东" value="华东" />
            <el-option label="华南" value="华南" />
            <el-option label="华北" value="华北" />
            <el-option label="华中" value="华中" />
            <el-option label="西南" value="西南" />
            <el-option label="西北" value="西北" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="filterForm.priority" placeholder="全部" clearable style="width: 120px;">
            <el-option label="全部" value="" />
            <el-option label="高" value="高" />
            <el-option label="中" value="中" />
            <el-option label="低" value="低" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleFilter">筛选</el-button>
          <el-button @click="handleFilterReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(24, 144, 255, 0.1);">
          <el-icon :size="24" color="#1890FF"><Box /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">总订单数</div>
          <div class="stat-value">{{ stats.totalOrders }}</div>
          <div class="stat-trend up">今日 +{{ stats.todayOrders }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(82, 196, 26, 0.1);">
          <el-icon :size="24" color="#52C41A"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">已签收</div>
          <div class="stat-value">{{ stats.deliveredCount }}</div>
          <div class="stat-trend up">签收率 {{ deliveryRate }}%</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="24" color="#FAAD14"><Clock /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">待配送</div>
          <div class="stat-value">{{ stats.pendingCount }}</div>
          <div class="stat-trend">{{ stats.urgentCount }} 件紧急</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(255, 77, 79, 0.1);">
          <el-icon :size="24" color="#FF4D4F"><Warning /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">异常订单</div>
          <div class="stat-value">{{ stats.exceptionCount }}</div>
          <div class="stat-trend down">需处理 {{ stats.unhandledExceptionCount }} 条</div>
        </div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="charts-row">
      <div class="chart-card chart-card--wide">
        <div class="chart-card-header">
          <span class="chart-title">订单趋势（近 7 天）</span>
        </div>
        <div class="chart-body" ref="trendChartRef" style="height: 320px;"></div>
      </div>
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">订单状态分布</span>
        </div>
        <div class="chart-body" ref="statusChartRef" style="height: 320px;"></div>
      </div>
    </div>

    <!-- 下方：近期订单 + 配送员排行 -->
    <div class="bottom-row">
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">近期订单</span>
          <el-button text type="primary" size="small" @click="$router.push('/orders')">查看全部</el-button>
        </div>
        <div class="chart-body">
          <el-table :data="recentOrders" size="small" style="width: 100%;">
            <el-table-column prop="orderNo" label="订单号" width="150" />
            <el-table-column prop="receiverAddress" label="收件地址" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <span class="status-tag" :class="'status-' + row.status">{{ statusMap[row.status] }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" width="160" />
          </el-table>
        </div>
      </div>
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">配送员排行榜</span>
          <el-button text type="primary" size="small" @click="$router.push('/couriers')">查看全部</el-button>
        </div>
        <div class="chart-body">
          <div class="rank-list">
            <div class="rank-item" v-for="(c, i) in topCouriers" :key="c.id">
              <span class="rank-num" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
              <div class="rank-info">
                <span class="rank-name">{{ c.realName || c.username }}</span>
                <span class="rank-count">{{ c.deliveryCount || 0 }} 单</span>
              </div>
              <el-progress
                :percentage="80 - i * 15"
                :show-text="false"
                :stroke-width="6"
                :color="i === 0 ? '#1890FF' : i === 1 ? '#52C41A' : '#FAAD14'"
              />
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Box, CircleCheck, Clock, Warning } from '@element-plus/icons-vue'
import api from '../api/index.js'
import * as echarts from 'echarts'

const router = useRouter()
const loading = ref(false)
const stats = ref({
  totalOrders: 0, todayOrders: 0, deliveredCount: 0,
  pendingCount: 0, urgentCount: 0, exceptionCount: 0, unhandledExceptionCount: 0
})

const recentOrders = ref([])
const topCouriers = ref([])

const filterForm = reactive({
  region: '', priority: ''
})

function handleFilter() {
  loadAllData()
}

function handleFilterReset() {
  filterForm.region = ''
  filterForm.priority = ''
  loadAllData()
}

const statusMap = { 0: '待分配', 1: '已分配', 2: '配送中', 3: '已签收', 4: '异常' }

const deliveryRate = computed(() => {
  if (stats.value.totalOrders === 0) return 0
  return ((stats.value.deliveredCount / stats.value.totalOrders) * 100).toFixed(1)
})

const trendChartRef = ref(null)
const statusChartRef = ref(null)
let trendChart = null
let statusChart = null

function initTrendChart() {
  if (!trendChartRef.value) return
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)

  // 模拟 7 天趋势数据
  const data = [
    { name: '05-17', total: 48, delivered: 32 },
    { name: '05-18', total: 52, delivered: 38 },
    { name: '05-19', total: 45, delivered: 30 },
    { name: '05-20', total: 58, delivered: 42 },
    { name: '05-21', total: 55, delivered: 40 },
    { name: '05-22', total: 60, delivered: 46 },
    { name: '05-23', total: stats.value.todayOrders || 18, delivered: 12 }
  ]

  trendChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: '#FFFFFF', borderColor: '#D9D9D9', textStyle: { color: '#262626' } },
    legend: { data: ['总订单', '已签收'], bottom: 0, textStyle: { color: '#8C8C8C' } },
    grid: { top: 20, right: 20, bottom: 30, left: 40 },
    xAxis: {
      type: 'category', data: data.map(d => d.name),
      axisLine: { lineStyle: { color: '#D9D9D9' } },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F0F0F0' } }
    },
    series: [
      { name: '总订单', type: 'bar', data: data.map(d => d.total), itemStyle: { color: '#1890FF', borderRadius: [4, 4, 0, 0] }, barWidth: 20 },
      { name: '已签收', type: 'bar', data: data.map(d => d.delivered), itemStyle: { color: '#52C41A', borderRadius: [4, 4, 0, 0] }, barWidth: 20 }
    ]
  })
}

function initStatusChart() {
  if (!statusChartRef.value) return
  if (statusChart) statusChart.dispose()
  statusChart = echarts.init(statusChartRef.value)

  const data = [
    { value: stats.value.pendingCount || 4, name: '待配送', itemStyle: { color: '#FAAD14' } },
    { value: stats.value.deliveredCount || 12, name: '已签收', itemStyle: { color: '#52C41A' } },
    { value: 6, name: '配送中', itemStyle: { color: '#1890FF' } },
    { value: stats.value.exceptionCount || 1, name: '异常', itemStyle: { color: '#FF4D4F' } },
    { value: 3, name: '待分配', itemStyle: { color: '#D9D9D9' } }
  ]

  statusChart.setOption({
    tooltip: { trigger: 'item', backgroundColor: '#FFFFFF', borderColor: '#D9D9D9', textStyle: { color: '#262626' } },
    legend: { bottom: 0, textStyle: { color: '#8C8C8C' } },
    series: [{
      type: 'pie', radius: ['45%', '70%'], center: ['50%', '45%'],
      data: data,
      label: { show: false },
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' } }
    }]
  })
}

async function loadAllData() {
  loading.value = true
  try {
    // 加载统计数据
    try {
      const statsRes = await api.get('/stats/overview')
      if (statsRes.code === 200 && statsRes.data) {
        stats.value = { ...statsRes.data }
      }
    } catch {}

    // 加载近期订单
    try {
      const params = { pageNum: 1, pageSize: 5 }
      if (filterForm.region) params.region = filterForm.region
      if (filterForm.priority) params.priority = filterForm.priority
      
      const orderRes = await api.get('/orders', { params })
      if (orderRes.code === 200) {
        recentOrders.value = (orderRes.data && orderRes.data.records) || orderRes.data || []
      }
    } catch {}

    // 加载配送员排行
    try {
      const courierRes = await api.get('/couriers', { params: { pageNum: 1, pageSize: 5 } })
      if (courierRes.code === 200) {
        const data = courierRes.data
        topCouriers.value = (data && data.records) || data || []
      }
    } catch {}
  } finally {
    loading.value = false
    await nextTick()
    initTrendChart()
    initStatusChart()
  }
}

onMounted(() => {
  loadAllData()
})
</script>

<style scoped>
.dashboard {
  max-width: 100%;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #262626;
  margin: 0;
}

.page-desc {
  font-size: 14px;
  color: #8C8C8C;
  margin: 4px 0 0;
}

.header-actions {
  display: flex;
  gap: 8px;
}

/* 统计卡片 */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
}

.stat-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-label {
  font-size: 14px;
  color: #8C8C8C;
  margin-bottom: 4px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #262626;
  line-height: 1;
  margin-bottom: 6px;
}

.stat-trend {
  font-size: 12px;
  color: #8C8C8C;
}

.stat-trend.up {
  color: #52C41A;
}

.stat-trend.down {
  color: #FF4D4F;
}

/* 搜索卡片 */
.search-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 16px 20px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.search-card :deep(.el-form-item) {
  margin-bottom: 0;
}

/* 图表区域 */
.charts-row {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 16px;
  margin-bottom: 24px;
}

.bottom-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 24px;
}

.chart-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.chart-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #F0F0F0;
}

.chart-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
}

.chart-body {
  padding: 16px 20px;
}

/* 状态标签 */
.status-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-0 { background: rgba(217, 217, 217, 0.2); color: #8C8C8C; }
.status-1 { background: rgba(24, 144, 255, 0.1); color: #1890FF; }
.status-2 { background: rgba(250, 173, 20, 0.1); color: #FAAD14; }
.status-3 { background: rgba(82, 196, 26, 0.1); color: #52C41A; }
.status-4 { background: rgba(255, 77, 79, 0.1); color: #FF4D4F; }

/* 排行榜 */
.rank-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rank-num {
  width: 24px;
  height: 24px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #8C8C8C;
  background: #F0F0F0;
  flex-shrink: 0;
}

.rank-num.rank-1 {
  background: rgba(24, 144, 255, 0.1);
  color: #1890FF;
}

.rank-num.rank-2 {
  background: rgba(82, 196, 26, 0.1);
  color: #52C41A;
}

.rank-num.rank-3 {
  background: rgba(250, 173, 20, 0.1);
  color: #FAAD14;
}

.rank-info {
  width: 100px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.rank-name {
  font-size: 14px;
  color: #262626;
  font-weight: 500;
}

.rank-count {
  font-size: 12px;
  color: #8C8C8C;
}

@media (max-width: 1024px) {
  .stat-cards { grid-template-columns: repeat(2, 1fr); }
  .charts-row { grid-template-columns: 1fr; }
  .bottom-row { grid-template-columns: 1fr; }
}

@media (max-width: 640px) {
  .stat-cards { grid-template-columns: 1fr; }
}
</style>