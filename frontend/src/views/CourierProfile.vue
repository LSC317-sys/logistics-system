<template>
  <div class="profile-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">个人中心</h2>
        <p class="page-desc">配送员：{{ info.name || '' }}</p>
      </div>
    </div>

    <div class="profile-grid">
      <!-- 基本信息 -->
      <div class="profile-card">
        <div class="card-title-bar">基本信息</div>
        <div class="info-list">
          <div class="info-row"><span class="label">姓名</span><span class="value">{{ info.name || '-' }}</span></div>
          <div class="info-row"><span class="label">手机</span><span class="value">{{ info.phone || '-' }}</span></div>
          <div class="info-row">
            <span class="label">状态</span>
            <el-tag :type="statusTagType(info.status)" size="small">{{ statusText(info.status) }}</el-tag>
          </div>
          <div class="info-row"><span class="label">服务评分</span><span class="value rating"><el-icon color="#FAAD14"><StarFilled /></el-icon> {{ info.rating || '--' }}</span></div>
          <div class="info-row"><span class="label">准时率</span><span class="value">{{ info.onTimeRate || 90 }}%</span></div>
          <div class="info-row"><span class="label">总配送量</span><span class="value">{{ info.totalOrders || 0 }} 单</span></div>
          <div class="info-row"><span class="label">当前负载</span><span class="value">{{ info.currentLoad || 0 }} / {{ info.maxLoad || 5 }}</span></div>
          <div v-if="info.latitude && info.longitude" class="info-row">
            <span class="label">当前位置</span>
            <span class="value coord">{{ Number(info.latitude).toFixed(4) }}, {{ Number(info.longitude).toFixed(4) }}</span>
          </div>
        </div>
      </div>

      <!-- 账号信息 -->
      <div class="profile-card">
        <div class="card-title-bar">账号信息</div>
        <div class="info-list">
          <div class="info-row"><span class="label">用户名</span><span class="value">{{ username }}</span></div>
          <div class="info-row"><span class="label">角色</span><el-tag type="warning" size="small">配送员</el-tag></div>
        </div>
      </div>

      <!-- 今日统计 -->
      <div class="profile-card">
        <div class="card-title-bar">今日统计</div>
        <div class="today-stats">
          <div class="today-item">
            <div class="today-val" style="color:#1890FF">{{ todayStats.totalAssigned }}</div>
            <div class="today-lbl">已分配</div>
          </div>
          <div class="today-item">
            <div class="today-val" style="color:#FAAD14">{{ todayStats.pendingPickup }}</div>
            <div class="today-lbl">待取件</div>
          </div>
          <div class="today-item">
            <div class="today-val" style="color:#52C41A">{{ todayStats.completed }}</div>
            <div class="today-lbl">已完成</div>
          </div>
        </div>
      </div>

      <!-- 绩效趋势 -->
      <div class="profile-card">
        <div class="card-title-bar">近7日完成趋势</div>
        <div ref="chartRef" class="chart-box-small"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { StarFilled } from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'
import api from '../api/index.js'
import * as echarts from 'echarts'

const userStore = useUserStore()
const username = computed(() => userStore.userInfo?.username || '')

const info = reactive({
  name: '', phone: '', status: 3, rating: '', onTimeRate: 90,
  totalOrders: 0, currentLoad: 0, maxLoad: 5, latitude: null, longitude: null
})

const todayStats = reactive({ totalAssigned: 0, pendingPickup: 0, completed: 0 })
const chartRef = ref(null)
let chart = null

const statusMap = { 1: '空闲', 2: '忙碌', 3: '配送中', 4: '离线' }
const statusTagMap = { 1: 'success', 2: 'warning', 3: '', 4: 'info' }

function statusText(s) { return statusMap[s] || '未知' }
function statusTagType(s) { return statusTagMap[s] || 'info' }

async function loadProfile() {
  try {
    const res = await api.get('/courier/profile')
    if (res.code === 200 && res.data) {
      Object.assign(info, res.data)
    }
  } catch {}
}

async function loadTodayStats() {
  try {
    const res = await api.get('/courier/today-stats')
    if (res.code === 200 && res.data) {
      Object.assign(todayStats, res.data)
    }
  } catch {}
}

function initChart() {
  if (!chartRef.value) return
  if (chart) chart.dispose()
  chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', top: 10, containLabel: true },
    xAxis: {
      type: 'category',
      data: ['5/17', '5/18', '5/19', '5/20', '5/21', '5/22', '5/23'],
      axisLabel: { color: '#8C8C8C', fontSize: 11 }
    },
    yAxis: {
      type: 'value', name: '单',
      splitLine: { lineStyle: { color: '#F0F0F0' } },
      axisLabel: { color: '#8C8C8C' }
    },
    series: [{
      type: 'line',
      data: [8, 10, 7, 12, 9, 11, 5],
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { color: '#1890FF', width: 2 },
      itemStyle: { color: '#1890FF' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(24, 144, 255, 0.15)' },
        { offset: 1, color: 'rgba(24, 144, 255, 0.01)' }
      ]) }
    }]
  })
}

onMounted(async () => {
  await Promise.all([loadProfile(), loadTodayStats()])
  nextTick(() => initChart())
})
</script>

<style scoped>
.profile-page { max-width: 100%; }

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

.profile-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.profile-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.card-title-bar {
  padding: 14px 20px;
  font-size: 15px;
  font-weight: 600;
  color: #262626;
  border-bottom: 1px solid #F0F0F0;
}

.info-list {
  padding: 8px 0;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 20px;
  font-size: 14px;
}

.info-row:not(:last-child) {
  border-bottom: 1px solid #FAFAFA;
}

.label {
  color: #8C8C8C;
  font-weight: 500;
}

.value {
  color: #262626;
  font-weight: 500;
}

.value.rating {
  display: flex;
  align-items: center;
  gap: 4px;
}

.value.coord {
  font-size: 12px;
  color: #595959;
  font-family: monospace;
}

.today-stats {
  display: flex;
  padding: 20px;
}

.today-item {
  flex: 1;
  text-align: center;
  position: relative;
}

.today-item:not(:last-child)::after {
  content: '';
  position: absolute;
  right: 0;
  top: 10%;
  height: 80%;
  width: 1px;
  background: #F0F0F0;
}

.today-val {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 6px;
}

.today-lbl {
  font-size: 13px;
  color: #8C8C8C;
}

.chart-box-small {
  width: 100%;
  height: 220px;
}

@media (max-width: 768px) {
  .profile-grid { grid-template-columns: 1fr; }
}
</style>