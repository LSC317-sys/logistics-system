<template>
  <div class="order-detail">
    <div class="page-header">
      <div>
        <h2 class="page-title">订单详情</h2>
        <p class="page-desc">运单号: {{ order?.orderNo || '--' }}</p>
      </div>
    </div>

    <div v-if="loading" class="loading-card">
      <el-icon :size="32" color="#1890FF" class="loading-icon"><Loading /></el-icon>
      <span>加载中...</span>
    </div>

    <template v-else-if="order">
      <!-- 状态横幅 -->
      <div class="status-banner" :class="'status-' + order.status">
        <div class="status-icon">
          <el-icon :size="32" color="#FFFFFF"><CircleCheckFilled v-if="order.status === 3" /><Clock v-else /></el-icon>
        </div>
        <div class="status-info">
          <div class="status-text">{{ order.statusText || statusText(order.status) }}</div>
          <div class="order-no-big">{{ order.orderNo }}</div>
        </div>
      </div>

      <!-- 物流时间线 -->
      <div class="table-card">
        <div class="card-title-bar">物流追踪</div>
        <el-timeline class="track-timeline">
          <el-timeline-item
            v-for="(step, index) in timelineSteps"
            :key="index"
            :timestamp="step.time"
            :color="step.active ? '#1890FF' : '#D9D9D9'"
            placement="top"
          >
            <div class="timeline-content">
              <span class="timeline-text" :class="{ active: step.active }">{{ step.text }}</span>
              <span class="timeline-desc" v-if="step.desc">{{ step.desc }}</span>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 订单信息 -->
      <div class="table-card">
        <div class="card-title-bar">订单信息</div>
        <div class="info-grid">
          <div class="info-section">
            <div class="info-title">
              <el-icon color="#1890FF"><User /></el-icon>
              <span>发件人</span>
            </div>
            <div class="info-row"><span class="label">姓名</span><span class="value">{{ order.senderName }}</span></div>
            <div class="info-row"><span class="label">手机</span><span class="value">{{ order.senderPhone }}</span></div>
            <div class="info-row"><span class="label">地址</span><span class="value">{{ order.senderAddress }}</span></div>
          </div>
          <div class="info-section">
            <div class="info-title">
              <el-icon color="#52C41A"><UserFilled /></el-icon>
              <span>收件人</span>
            </div>
            <div class="info-row"><span class="label">姓名</span><span class="value">{{ order.receiverName }}</span></div>
            <div class="info-row"><span class="label">手机</span><span class="value">{{ order.receiverPhone }}</span></div>
            <div class="info-row"><span class="label">地址</span><span class="value">{{ order.receiverAddress }}</span></div>
          </div>
        </div>
        <div class="info-section">
          <div class="info-title">
            <el-icon color="#FAAD14"><Box /></el-icon>
            <span>物品信息</span>
          </div>
          <div class="info-row"><span class="label">物品名称</span><span class="value">{{ order.goodsName || '--' }}</span></div>
        </div>
      </div>

      <!-- 配送员信息 -->
      <div v-if="order.courierName || order.courierPhone" class="table-card">
        <div class="card-title-bar">配送员信息</div>
        <div class="courier-info">
          <div class="courier-row">
            <span class="label">姓名</span><span class="value">{{ order.courierName || '--' }}</span>
          </div>
          <div class="courier-row">
            <span class="label">手机</span><span class="value">{{ order.courierPhone || '--' }}</span>
          </div>
        </div>
      </div>
    </template>

    <div v-else class="empty-card">
      <el-empty description="订单不存在" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Loading, CircleCheckFilled, Clock, User, UserFilled, Box } from '@element-plus/icons-vue'
import api from '../../api/index.js'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const order = ref(null)

const statusMap = { 1: '待取件', 2: '配送中', 3: '已签收', 4: '异常' }
function statusText(s) { return statusMap[s] || '未知' }

const timelineSteps = computed(() => {
  if (!order.value) return []
  const steps = [
    { text: '已下单', time: order.value.createTime, active: true },
    { text: '已取件', time: order.value.pickupTime, active: order.value.status >= 1 },
    { text: '配送中', time: order.value.dispatchTime, active: order.value.status >= 2 },
    { text: '已签收', time: order.value.completeTime, active: order.value.status >= 3 }
  ]
  if (order.value.status === 4) {
    steps.push({ text: '异常订单', time: order.value.exceptionTime, active: true, desc: order.value.exceptionRemark })
  }
  return steps
})

async function loadOrder() {
  const orderNo = route.params.orderNo
  if (!orderNo) return
  loading.value = true
  try {
    const res = await api.get(`/orders/${orderNo}`)
    if (res.code === 200) {
      order.value = res.data
    } else {
      order.value = null
    }
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadOrder()
})
</script>

<style scoped>
.order-detail { max-width: 100%; }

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

.loading-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 60px 0;
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  color: #8C8C8C;
}

.loading-icon {
  animation: spin 1.5s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.status-banner {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 24px;
  border-radius: 8px;
  margin-bottom: 16px;
  color: #FFFFFF;
}

.status-1 { background: linear-gradient(135deg, #FAAD14 0%, #D48806 100%); }
.status-2 { background: linear-gradient(135deg, #1890FF 0%, #096DD9 100%); }
.status-3 { background: linear-gradient(135deg, #52C41A 0%, #389E0D 100%); }
.status-4 { background: linear-gradient(135deg, #FF4D4F 0%, #CF1322 100%); }

.status-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
}

.status-info {
  flex: 1;
}

.status-text {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 4px;
}

.order-no-big {
  font-size: 14px;
  opacity: 0.9;
}

.table-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  margin-bottom: 16px;
}

.card-title-bar {
  padding: 16px 20px;
  font-size: 16px;
  font-weight: 600;
  color: #262626;
  border-bottom: 1px solid #F0F0F0;
}

.track-timeline {
  padding: 20px;
}

.timeline-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.timeline-text {
  font-size: 15px;
  color: #262626;
  font-weight: 500;
}

.timeline-text.active {
  color: #1890FF;
}

.timeline-desc {
  font-size: 13px;
  color: #8C8C8C;
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  padding: 20px;
}

.info-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.info-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #262626;
  margin-bottom: 4px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
}

.label {
  color: #8C8C8C;
  min-width: 60px;
}

.value {
  color: #262626;
  font-weight: 500;
  text-align: right;
  flex: 1;
  margin-left: 16px;
}

.courier-info {
  padding: 20px;
}

.courier-row {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  font-size: 14px;
}

.courier-row:not(:last-child) {
  border-bottom: 1px solid #FAFAFA;
}

.empty-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 60px 0;
}
</style>