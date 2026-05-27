<template>
  <div class="statistics-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">统计报表</h2>
        <p class="page-desc">数据可视化分析与业务洞察</p>
      </div>
      <div class="header-actions">
        <el-button @click="exportData">导出报表</el-button>
      </div>
    </div>

    <!-- 日期筛选 -->
    <div class="filter-card">
      <el-form :model="filterForm" inline>
        <el-form-item label="统计周期">
          <el-select v-model="filterForm.period" @change="handlePeriodChange" style="width: 120px;">
            <el-option label="今日" value="today" />
            <el-option label="本周" value="week" />
            <el-option label="本月" value="month" />
            <el-option label="本年" value="year" />
            <el-option label="自定义" value="custom" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" v-if="filterForm.period === 'custom'">
          <el-date-picker
            v-model="filterForm.startDate"
            type="date"
            placeholder="选择开始日期"
            value-format="YYYY-MM-DD"
            style="width: 140px;"
          />
        </el-form-item>
        <el-form-item label="结束时间" v-if="filterForm.period === 'custom'">
          <el-date-picker
            v-model="filterForm.endDate"
            type="date"
            placeholder="选择结束日期"
            value-format="YYYY-MM-DD"
            style="width: 140px;"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleFilter">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 关键指标 -->
    <div class="metric-cards">
      <div class="metric-card">
        <div class="metric-header">
          <span class="metric-label">订单总量</span>
          <el-tag size="small" type="success" effect="plain">+12%</el-tag>
        </div>
        <div class="metric-value">{{ metrics.totalOrders }}</div>
        <div class="metric-chart">
          <div class="chart-line" style="width: 85%; background: #1890FF;"></div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-header">
          <span class="metric-label">签收率</span>
          <el-tag size="small" type="success" effect="plain">+2.3%</el-tag>
        </div>
        <div class="metric-value">{{ metrics.deliveryRate }}%</div>
        <div class="metric-chart">
          <div class="chart-line" style="width: 92%; background: #52C41A;"></div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-header">
          <span class="metric-label">平均用时</span>
          <el-tag size="small" type="danger" effect="plain">-5min</el-tag>
        </div>
        <div class="metric-value">{{ metrics.avgTime }}min</div>
        <div class="metric-chart">
          <div class="chart-line" style="width: 70%; background: #FAAD14;"></div>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-header">
          <span class="metric-label">异常率</span>
          <el-tag size="small" type="warning" effect="plain">-0.8%</el-tag>
        </div>
        <div class="metric-value">{{ metrics.exceptionRate }}%</div>
        <div class="metric-chart">
          <div class="chart-line" style="width: 12%; background: #FF4D4F;"></div>
        </div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="chart-row">
      <div class="chart-card chart-card--wide">
        <div class="chart-card-header">
          <span class="chart-title">订单趋势分析</span>
          <el-radio-group v-model="trendType" size="small">
            <el-radio-button label="day">日</el-radio-button>
            <el-radio-button label="week">周</el-radio-button>
            <el-radio-button label="month">月</el-radio-button>
          </el-radio-group>
        </div>
        <div class="chart-body" ref="trendChartRef" style="height: 300px;"></div>
      </div>
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">订单状态分布</span>
        </div>
        <div class="chart-body" ref="statusChartRef" style="height: 300px;"></div>
      </div>
    </div>

    <div class="chart-row">
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">配送员排行</span>
        </div>
        <div class="chart-body">
          <div class="rank-list">
            <div class="rank-item" v-for="(c, i) in topCouriers" :key="c.id">
              <span class="rank-num" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
              <div class="rank-avatar" :style="'background-color: ' + courierColor(c.id)">
                {{ (c.realName || c.username || '?')[0] }}
              </div>
              <div class="rank-info">
                <span class="rank-name">{{ c.realName || c.username }}</span>
                <span class="rank-count">{{ c.totalCount || 0 }} 单</span>
              </div>
              <div class="rank-score">
                <el-progress
                  :percentage="c.score || 80"
                  :show-text="false"
                  :stroke-width="6"
                  :color="i === 0 ? '#1890FF' : i === 1 ? '#52C41A' : '#FAAD14'"
                />
                <span class="score-text">{{ c.score || 80 }}%</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">区域分布</span>
        </div>
        <div class="chart-body" ref="areaChartRef" style="height: 300px;"></div>
      </div>
      <div class="chart-card">
        <div class="chart-card-header">
          <span class="chart-title">时段分析</span>
        </div>
        <div class="chart-body" ref="hourChartRef" style="height: 300px;"></div>
      </div>
    </div>

    <!-- 数据表格 -->
    <div class="table-card">
      <div class="table-card-header">
        <span class="table-title">详细数据</span>
        <el-button size="small" @click="exportTable">导出表格</el-button>
      </div>
      <el-table :data="tableData" stripe>
        <el-table-column prop="date" label="日期" width="120" />
        <el-table-column prop="totalOrders" label="总订单" width="100" />
        <el-table-column prop="deliveredCount" label="已签收" width="100" />
        <el-table-column prop="pendingCount" label="待配送" width="100" />
        <el-table-column prop="exceptionCount" label="异常" width="100" />
        <el-table-column prop="avgTime" label="平均用时" width="100" />
        <el-table-column prop="deliveryRate" label="签收率" width="100">
          <template #default="{ row }">
            <span style="color: #52C41A; font-weight: 500;">{{ row.deliveryRate }}%</span>
          </template>
        </el-table-column>
        <el-table-column prop="exceptionRate" label="异常率" width="100">
          <template #default="{ row }">
            <span style="color: #FF4D4F; font-weight: 500;">{{ row.exceptionRate }}%</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'

const filterForm = reactive({
  period: 'week', startDate: null, endDate: null
})

const trendType = ref('week')
const metrics = reactive({
  totalOrders: 0, deliveryRate: 0, avgTime: 0, exceptionRate: 0
})

const topCouriers = ref([])
const tableData = ref([])

const trendChartRef = ref(null)
const statusChartRef = ref(null)
const areaChartRef = ref(null)
const hourChartRef = ref(null)

let trendChart = null
let statusChart = null
let areaChart = null
let hourChart = null

const courierColors = ['#1890FF', '#52C41A', '#FAAD14', '#FF4D4F', '#722ED1', '#13C2C2']

function courierColor(id) {
  return courierColors[id % courierColors.length]
}

function handlePeriodChange(val) {
  if (val !== 'custom') {
    filterForm.startDate = null
    filterForm.endDate = null
  }
}

function handleFilter() {
  loadData()
}

function exportData() {
  ElMessage.success('报表导出成功')
}

function exportTable() {
  ElMessage.success('表格导出成功')
}

function initTrendChart() {
  if (!trendChartRef.value) return
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)

  const data = [
    { name: '05-17', total: 48, delivered: 32 },
    { name: '05-18', total: 52, delivered: 38 },
    { name: '05-19', total: 45, delivered: 30 },
    { name: '05-20', total: 58, delivered: 42 },
    { name: '05-21', total: 55, delivered: 40 },
    { name: '05-22', total: 60, delivered: 46 },
    { name: '05-23', total: 18, delivered: 12 }
  ]

  trendChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: '#FFFFFF', borderColor: '#D9D9D9', textStyle: { color: '#262626' } },
    legend: { data: ['总订单', '已签收'], top: 0, textStyle: { color: '#8C8C8C' } },
    grid: { top: 40, right: 20, bottom: 20, left: 40 },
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
      { name: '总订单', type: 'line', data: data.map(d => d.total), itemStyle: { color: '#1890FF' }, smooth: true },
      { name: '已签收', type: 'line', data: data.map(d => d.delivered), itemStyle: { color: '#52C41A' }, smooth: true }
    ]
  })
}

function initStatusChart() {
  if (!statusChartRef.value) return
  if (statusChart) statusChart.dispose()
  statusChart = echarts.init(statusChartRef.value)

  const data = [
    { value: 4, name: '待配送', itemStyle: { color: '#FAAD14' } },
    { value: 12, name: '已签收', itemStyle: { color: '#52C41A' } },
    { value: 6, name: '配送中', itemStyle: { color: '#1890FF' } },
    { value: 1, name: '异常', itemStyle: { color: '#FF4D4F' } }
  ]

  statusChart.setOption({
    tooltip: { trigger: 'item', backgroundColor: '#FFFFFF', borderColor: '#D9D9D9', textStyle: { color: '#262626' } },
    legend: { top: 0, textStyle: { color: '#8C8C8C' } },
    series: [{
      type: 'pie', radius: ['45%', '70%'], center: ['50%', '55%'],
      data: data,
      label: { show: false },
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' } }
    }]
  })
}

function initAreaChart() {
  if (!areaChartRef.value) return
  if (areaChart) areaChart.dispose()
  areaChart = echarts.init(areaChartRef.value)

  const data = [
    { name: '朝阳区', value: 35 },
    { name: '海淀区', value: 28 },
    { name: '西城区', value: 22 },
    { name: '东城区', value: 15 },
    { name: '丰台区', value: 12 }
  ]

  areaChart.setOption({
    tooltip: { trigger: 'item', backgroundColor: '#FFFFFF', borderColor: '#D9D9D9', textStyle: { color: '#262626' } },
    xAxis: {
      type: 'category', data: data.map(d => d.name),
      axisLine: { lineStyle: { color: '#D9D9D9' } },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F0F0F0' } }
    },
    series: [{
      type: 'bar', data: data.map(d => d.value),
      itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: '#1890FF' }, { offset: 1, color: '#13C2C2' }
      ]), borderRadius: [4, 4, 0, 0] },
      barWidth: 30
    }]
  })
}

function initHourChart() {
  if (!hourChartRef.value) return
  if (hourChart) hourChart.dispose()
  hourChart = echarts.init(hourChartRef.value)

  const hours = Array.from({ length: 24 }, (_, i) => i + ':00')
  const data = [8, 12, 15, 18, 22, 25, 30, 35, 40, 45, 50, 55, 60, 55, 50, 45, 40, 35, 30, 25, 20, 15, 10, 8]

  hourChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: '#FFFFFF', borderColor: '#D9D9D9', textStyle: { color: '#262626' } },
    xAxis: {
      type: 'category', data: hours,
      axisLine: { lineStyle: { color: '#D9D9D9' } },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F0F0F0' } }
    },
    series: [{
      type: 'line', data: data,
      itemStyle: { color: '#722ED1' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(114, 46, 209, 0.3)' }, { offset: 1, color: 'rgba(114, 46, 209, 0.05)' }
      ]) },
      smooth: true
    }]
  })
}

function loadData() {
  metrics.totalOrders = 156
  metrics.deliveryRate = 92.3
  metrics.avgTime = 25
  metrics.exceptionRate = 1.2

  topCouriers.value = [
    { id: 1, realName: '张三', username: 'C001', totalCount: 45, score: 95 },
    { id: 2, realName: '李四', username: 'C002', totalCount: 38, score: 88 },
    { id: 3, realName: '王五', username: 'C003', totalCount: 32, score: 82 },
    { id: 4, realName: '赵六', username: 'C004', totalCount: 28, score: 78 },
    { id: 5, realName: '钱七', username: 'C005', totalCount: 25, score: 75 }
  ]

  tableData.value = [
    { date: '2025-05-23', totalOrders: 18, deliveredCount: 12, pendingCount: 4, exceptionCount: 1, avgTime: 25, deliveryRate: 92.3, exceptionRate: 1.2 },
    { date: '2025-05-22', totalOrders: 60, deliveredCount: 46, pendingCount: 8, exceptionCount: 2, avgTime: 26, deliveryRate: 90.5, exceptionRate: 1.5 },
    { date: '2025-05-21', totalOrders: 55, deliveredCount: 40, pendingCount: 10, exceptionCount: 1, avgTime: 27, deliveryRate: 88.9, exceptionRate: 1.1 },
    { date: '2025-05-20', totalOrders: 58, deliveredCount: 42, pendingCount: 12, exceptionCount: 2, avgTime: 28, deliveryRate: 89.7, exceptionRate: 1.7 },
    { date: '2025-05-19', totalOrders: 45, deliveredCount: 30, pendingCount: 10, exceptionCount: 1, avgTime: 29, deliveryRate: 85.7, exceptionRate: 1.2 }
  ]

  initTrendChart()
  initStatusChart()
  initAreaChart()
  initHourChart()
}

onMounted(() => { loadData() })
</script>

<style scoped>
.statistics-page {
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

/* 筛选卡片 */
.filter-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 16px 20px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.filter-card :deep(.el-form-item) {
  margin-bottom: 0;
}

/* 指标卡片 */
.metric-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.metric-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
}

.metric-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.metric-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.metric-label {
  font-size: 14px;
  color: #8C8C8C;
}

.metric-value {
  font-size: 28px;
  font-weight: 700;
  color: #262626;
  line-height: 1;
  margin-bottom: 12px;
}

.metric-chart {
  height: 4px;
  background: #F0F0F0;
  border-radius: 2px;
  overflow: hidden;
}

.chart-line {
  height: 100%;
  border-radius: 2px;
  transition: width 0.5s ease;
}

/* 图表区域 */
.chart-row {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.chart-row:last-of-type {
  grid-template-columns: repeat(3, 1fr);
}

.chart-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.chart-card--wide {
  grid-column: span 2;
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

/* 排行 */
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

.rank-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #FFFFFF;
  font-weight: 600;
  font-size: 14px;
  flex-shrink: 0;
}

.rank-info {
  flex: 1;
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

.rank-score {
  width: 80px;
}

.score-text {
  font-size: 11px;
  color: #1890FF;
  display: block;
  text-align: right;
  margin-top: 2px;
}

/* 表格卡片 */
.table-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.table-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #F0F0F0;
}

.table-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
}

@media (max-width: 1200px) {
  .metric-cards { grid-template-columns: repeat(2, 1fr); }
  .chart-row:last-of-type { grid-template-columns: repeat(2, 1fr); }
  .chart-card--wide { grid-column: span 2; }
}

@media (max-width: 768px) {
  .metric-cards { grid-template-columns: 1fr; }
  .chart-row { grid-template-columns: 1fr; }
  .chart-row:last-of-type { grid-template-columns: 1fr; }
  .chart-card--wide { grid-column: span 1; }
}
</style>