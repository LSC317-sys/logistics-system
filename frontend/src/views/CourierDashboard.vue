<template>
  <div class="courier-dashboard">
    <div class="page-header">
      <div>
        <h2 class="page-title">配送员工作台</h2>
        <p class="page-desc">欢迎回来，{{ overview.courier?.name || '配送员' }}！</p>
      </div>
      <div class="status-badge" :class="'status-' + (overview.courier?.status || 3)">
        <span class="status-dot"></span>
        {{ statusText(overview.courier?.status) }}
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(24, 144, 255, 0.1);">
          <el-icon :size="24" color="#1890FF"><Box /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">总任务</div>
          <div class="stat-value">{{ overview.totalTasks || 0 }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="24" color="#FAAD14"><Clock /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">待取件</div>
          <div class="stat-value" style="color: #FAAD14;">{{ overview.pendingPickup || 0 }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(24, 144, 255, 0.1);">
          <el-icon :size="24" color="#1890FF"><Van /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">配送中</div>
          <div class="stat-value" style="color: #1890FF;">{{ overview.delivering || 0 }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(82, 196, 26, 0.1);">
          <el-icon :size="24" color="#52C41A"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">已完成</div>
          <div class="stat-value" style="color: #52C41A;">{{ overview.completed || 0 }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="24" color="#FAAD14"><StarFilled /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">服务评分</div>
          <div class="stat-value" style="color: #FAAD14;">{{ overview.courier?.rating || '--' }}</div>
        </div>
      </div>
    </div>

    <div class="content-grid">
      <!-- 今日趋势 -->
      <div class="table-card">
        <div class="card-title-bar">
          <span>今日任务趋势</span>
        </div>
        <div ref="trendChartRef" class="chart-box"></div>
      </div>

      <!-- 近期任务 -->
      <div class="table-card">
        <div class="card-title-bar">
          <span>近期任务</span>
        </div>
        <el-table :data="recentTasks" stripe size="small">
          <el-table-column prop="orderNo" label="运单号" width="180" />
          <el-table-column prop="receiverAddress" label="目的地" min-width="160" show-overflow-tooltip />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="时间" width="160" />
        </el-table>
      </div>
    </div>

    <!-- 快捷操作 -->
    <div class="table-card">
      <div class="card-title-bar">
        <span>快捷操作</span>
      </div>
      <div class="quick-actions">
        <router-link to="/courier/tasks" class="action-item">
          <el-icon :size="28" color="#1890FF"><List /></el-icon>
          <span>查看任务</span>
        </router-link>
        <router-link to="/track" class="action-item">
          <el-icon :size="28" color="#52C41A"><Location /></el-icon>
          <span>实时轨迹</span>
        </router-link>
        <router-link to="/courier/profile" class="action-item">
          <el-icon :size="28" color="#FAAD14"><UserFilled /></el-icon>
          <span>个人中心</span>
        </router-link>
        <a class="action-item" @click="showFeedback = true" style="cursor:pointer">
          <el-icon :size="28" color="#722ED1"><ChatLineSquare /></el-icon>
          <span>意见反馈</span>
        </a>
      </div>
    </div>
  </div>

  <!-- 反馈对话框 -->
  <el-dialog v-model="showFeedback" title="意见反馈" width="500px" destroy-on-close>
    <FeedbackForm
      v-if="userStore.userInfo"
      :submitterId="userStore.userInfo.id || userStore.userInfo.userId || 1"
      submitterRole="COURIER"
      :submitterName="userStore.userInfo.realName || userStore.userInfo.username || ''"
      @submitted="showFeedback = false"
    />
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { Box, Clock, Van, CircleCheck, StarFilled, List, Location, UserFilled, ChatLineSquare } from '@element-plus/icons-vue'
import api from '../api/index.js'
import { useUserStore } from '../store/user'
import FeedbackForm from '../components/FeedbackForm.vue'
import * as echarts from 'echarts'

const userStore = useUserStore()

const loading = ref(false)
const showFeedback = ref(false)
const trendChartRef = ref(null)
let trendChart = null

const overview = reactive({
  totalTasks: 0, pendingPickup: 0, delivering: 0, completed: 0,
  courier: null
})

const recentTasks = ref([])

const statusMap = { 1: '待取件', 2: '配送中', 3: '已签收', 4: '异常' }
const statusTagTypeMap = { 1: 'warning', 2: '', 3: 'success', 4: 'danger' }

function statusText(s) { return statusMap[s] || '未知' }
function statusTagType(s) { return statusTagTypeMap[s] || 'info' }

async function loadData() {
  loading.value = true
  try {
    const res = await api.get('/courier/overview')
    if (res.code === 200 && res.data) {
      const d = res.data
      overview.totalTasks = d.totalTasks || 0
      overview.pendingPickup = d.pendingPickup || 0
      overview.delivering = d.delivering || 0
      overview.completed = d.completed || 0
      overview.courier = d.courier || null
      recentTasks.value = (d.recentTasks || []).slice(0, 5)
    }
  } catch (e) {
    console.error('加载失败', e)
  } finally {
    loading.value = false
    nextTick(() => initChart())
  }
}

function initChart() {
  if (!trendChartRef.value) return
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', top: 10, containLabel: true },
    xAxis: {
      type: 'category',
      data: ['6:00', '8:00', '10:00', '12:00', '14:00', '16:00', '18:00', '20:00'],
      axisLine: { lineStyle: { color: '#D9D9D9' } },
      axisLabel: { color: '#8C8C8C' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F0F0F0' } },
      axisLabel: { color: '#8C8C8C' }
    },
    series: [{
      name: '完成量',
      type: 'bar',
      data: [2, 5, 3, 7, 4, 6, 2, 1],
      itemStyle: { color: '#1890FF', borderRadius: [4, 4, 0, 0] },
      barWidth: 16
    }]
  })
}

onMounted(() => { loadData() })
</script>

<style scoped>
.courier-dashboard { max-width: 100%; }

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

.status-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.status-1 { background: rgba(250, 173, 20, 0.1); color: #D48806; }
.status-1 .status-dot { background: #FAAD14; }

.status-2 { background: rgba(24, 144, 255, 0.1); color: #1890FF; }
.status-2 .status-dot { background: #1890FF; }

.status-3 { background: rgba(82, 196, 26, 0.1); color: #389E0D; }
.status-3 .status-dot { background: #52C41A; }

.status-4 { background: rgba(255, 77, 79, 0.1); color: #CF1322; }
.status-4 .status-dot { background: #FF4D4F; }

.stat-cards {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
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
}

.content-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 24px;
}

.table-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.card-title-bar {
  padding: 16px 20px;
  font-size: 16px;
  font-weight: 600;
  color: #262626;
  border-bottom: 1px solid #F0F0F0;
}

.chart-box {
  width: 100%;
  height: 260px;
}

.quick-actions {
  display: flex;
  gap: 24px;
  padding: 24px 20px;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 20px 28px;
  border-radius: 8px;
  border: 1px solid #F0F0F0;
  text-decoration: none;
  color: #262626;
  font-size: 14px;
  transition: all 0.2s ease;
}

.action-item:hover {
  border-color: #1890FF;
  box-shadow: 0 2px 8px rgba(24, 144, 255, 0.15);
}

@media (max-width: 768px) {
  .stat-cards { grid-template-columns: repeat(2, 1fr); }
  .content-grid { grid-template-columns: 1fr; }
}
</style>