<template>
  <div class="tracking-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">轨迹追踪</h2>
        <p class="page-desc">实时追踪配送员位置与订单状态</p>
      </div>
    </div>

    <!-- 搜索区 -->
    <div class="search-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="订单号">
          <el-input v-model="searchForm.orderNo" placeholder="请输入订单号" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="配送员">
          <el-select v-model="searchForm.courierId" placeholder="选择配送员" clearable filterable style="width: 180px;">
            <el-option v-for="c in courierList" :key="c.id" :label="c.realName || c.username" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 主区域 -->
    <div class="tracking-main">
      <!-- 左侧：地图 -->
      <div class="tracking-left">
        <div class="card-title-bar">
          <span class="card-title">实时位置</span>
          <div class="card-actions">
            <el-button size="small" @click="centerMap">居中</el-button>
            <el-button size="small" @click="refreshPositions">刷新</el-button>
          </div>
        </div>
        <div class="map-container" ref="mapContainer">
          <div class="map-placeholder">
            <el-icon :size="48" color="#D9D9D9"><MapLocation /></el-icon>
            <p>高德地图 / 百度地图集成区域</p>
            <p style="font-size: 12px; color: #BFBFBF;">实时显示配送员位置与轨迹</p>
          </div>
        </div>
      </div>

      <!-- 右侧：订单列表与详情 -->
      <div class="tracking-right">
        <el-tabs v-model="activeTab" class="tracking-tabs">
          <el-tab-pane label="配送中订单" name="delivering">
            <div class="order-scroll">
              <div
                v-for="order in deliveringOrders"
                :key="order.id"
                class="order-card"
                :class="{ 'order-card--selected': selectedOrderId === order.id }"
                @click="selectOrder(order)"
              >
                <div class="order-card-header">
                  <span class="order-no">{{ order.orderNo || '#' + order.id }}</span>
                  <span class="order-status status-2">配送中</span>
                </div>
                <div class="order-card-body">
                  <div class="order-address">{{ order.receiverAddress }}</div>
                  <div class="order-info">
                    <span>{{ order.receiverName }}</span>
                    <span>{{ order.receiverPhone }}</span>
                  </div>
                  <div class="order-courier">
                    <el-icon><User /></el-icon>
                    {{ order.courierName || order.courierUsername || '未分配' }}
                  </div>
                </div>
                <div class="order-card-footer">
                  <span>预计送达：{{ order.estimatedTime || '--:--' }}</span>
                  <span>距离：{{ order.distance || '--' }}km</span>
                </div>
              </div>
              <el-empty v-if="deliveringOrders.length === 0" description="暂无配送中订单" />
            </div>
          </el-tab-pane>
          <el-tab-pane label="配送员列表" name="couriers">
            <div class="courier-scroll">
              <div
                v-for="courier in courierList"
                :key="courier.id"
                class="courier-card"
                :class="{ 'courier-card--selected': selectedCourierId === courier.id }"
                @click="selectCourier(courier)"
              >
                <div class="courier-avatar" :style="'background-color: ' + courierColor(courier.id)">
                  {{ (courier.realName || courier.username || '?')[0] }}
                </div>
                <div class="courier-info">
                  <div class="courier-name">{{ courier.realName || courier.username }}</div>
                  <div class="courier-status" :class="'cs-' + (courier.status || 0)">
                    {{ courierStatusMap[courier.status || 0] }}
                  </div>
                  <div class="courier-meta">
                    <span>今日 {{ courier.todayCount || 0 }} 单</span>
                    <span>位置：{{ courier.position || '未知' }}</span>
                  </div>
                </div>
                <div class="courier-actions">
                  <el-button size="small" text @click="callCourier(courier)">呼叫</el-button>
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <!-- 底部：订单详情 -->
    <div class="tracking-detail" v-if="selectedOrder">
      <div class="detail-header">
        <span class="detail-title">订单详情</span>
        <el-button size="small" @click="selectedOrder = null">关闭</el-button>
      </div>
      <div class="detail-content">
        <div class="detail-row"><span class="detail-label">订单号</span><span>{{ selectedOrder.orderNo || '#' + selectedOrder.id }}</span></div>
        <div class="detail-row"><span class="detail-label">收件人</span><span>{{ selectedOrder.receiverName }}</span></div>
        <div class="detail-row"><span class="detail-label">收件电话</span><span>{{ selectedOrder.receiverPhone }}</span></div>
        <div class="detail-row"><span class="detail-label">收件地址</span><span>{{ selectedOrder.receiverAddress }}</span></div>
        <div class="detail-row"><span class="detail-label">配送员</span><span>{{ selectedOrder.courierName || selectedOrder.courierUsername || '未分配' }}</span></div>
        <div class="detail-row"><span class="detail-label">状态</span><span class="status-tag status-2">配送中</span></div>
        <div class="detail-row"><span class="detail-label">开始时间</span><span>{{ selectedOrder.dispatchTime || '--' }}</span></div>
        <div class="detail-row"><span class="detail-label">预计送达</span><span>{{ selectedOrder.estimatedTime || '--:--' }}</span></div>
        <div class="detail-row"><span class="detail-label">距离</span><span>{{ selectedOrder.distance || '--' }} km</span></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { MapLocation, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../api/index.js'

const searchForm = reactive({ orderNo: '', courierId: null })
const activeTab = ref('delivering')
const deliveringOrders = ref([])
const courierList = ref([])
const selectedOrderId = ref(null)
const selectedCourierId = ref(null)
const selectedOrder = ref(null)

const courierStatusMap = { 0: '空闲', 1: '忙碌', 2: '离线' }
const courierColors = ['#1890FF', '#52C41A', '#FAAD14', '#FF4D4F', '#722ED1', '#13C2C2', '#EB2F96', '#F5222D']

function courierColor(id) {
  return courierColors[id % courierColors.length]
}

async function loadDeliveringOrders() {
  try {
    const res = await api.get('/orders', { params: { status: 2, pageNum: 1, pageSize: 100 } })
    if (res.code === 200) {
      deliveringOrders.value = (res.data && res.data.records) || res.data || []
    }
  } catch {}
}

async function loadCouriers() {
  try {
    const res = await api.get('/couriers', { params: { pageNum: 1, pageSize: 100 } })
    if (res.code === 200) {
      courierList.value = (res.data && res.data.records) || res.data || []
    }
  } catch {}
}

function handleSearch() {
  loadDeliveringOrders()
}

function handleReset() {
  searchForm.orderNo = ''
  searchForm.courierId = null
  loadDeliveringOrders()
}

function selectOrder(order) {
  selectedOrderId.value = order.id
  selectedOrder.value = order
}

function selectCourier(courier) {
  selectedCourierId.value = courier.id
}

function callCourier(courier) {
  ElMessage.info(`呼叫 ${courier.realName || courier.username}：${courier.phone || '无电话'}`)
}

function centerMap() {
  ElMessage.info('地图已居中')
}

function refreshPositions() {
  loadDeliveringOrders()
  loadCouriers()
}

onMounted(() => {
  loadDeliveringOrders()
  loadCouriers()
})
</script>

<style scoped>
.tracking-page {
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

/* 主区域 */
.tracking-main {
  display: grid;
  grid-template-columns: 1fr 400px;
  gap: 16px;
  margin-bottom: 16px;
  min-height: 500px;
}

.tracking-left,
.tracking-right {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.card-title-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #F0F0F0;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
}

.card-actions {
  display: flex;
  gap: 8px;
}

/* 地图 */
.map-container {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.map-placeholder {
  text-align: center;
  color: #8C8C8C;
}

.map-placeholder p {
  margin-top: 8px;
  font-size: 14px;
}

/* 右侧标签页 */
.tracking-tabs {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.tracking-tabs :deep(.el-tabs__header) {
  margin: 0;
  padding: 0 20px;
  background: #FFFFFF;
}

.tracking-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow: hidden;
}

.order-scroll,
.courier-scroll {
  height: 100%;
  overflow-y: auto;
  padding: 8px;
}

/* 订单卡片 */
.order-card {
  padding: 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 8px;
  border: 1px solid transparent;
}

.order-card:hover {
  background-color: #FAFAFA;
  border-color: #D9D9D9;
}

.order-card--selected {
  background-color: #E6F7FF;
  border-color: #1890FF;
}

.order-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.order-no {
  font-family: monospace;
  font-size: 13px;
  color: #1890FF;
  font-weight: 500;
}

.order-status {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 3px;
}

.status-2 { background: rgba(250, 173, 20, 0.1); color: #FAAD14; }

.order-card-body {
  margin-bottom: 8px;
}

.order-address {
  font-size: 14px;
  color: #262626;
  margin-bottom: 4px;
}

.order-info {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #8C8C8C;
  margin-bottom: 4px;
}

.order-courier {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #1890FF;
}

.order-card-footer {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #BFBFBF;
}

/* 配送员卡片 */
.courier-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 8px;
  border: 1px solid transparent;
}

.courier-card:hover {
  background-color: #FAFAFA;
  border-color: #D9D9D9;
}

.courier-card--selected {
  background-color: #E6F7FF;
  border-color: #1890FF;
}

.courier-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #FFFFFF;
  font-weight: 600;
  font-size: 16px;
  flex-shrink: 0;
}

.courier-info {
  flex: 1;
}

.courier-name {
  font-size: 14px;
  font-weight: 500;
  color: #262626;
}

.courier-status {
  font-size: 12px;
  font-weight: 500;
  margin: 2px 0;
}

.cs-0 { color: #52C41A; }
.cs-1 { color: #FAAD14; }
.cs-2 { color: #8C8C8C; }

.courier-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #8C8C8C;
}

.courier-actions {
  flex-shrink: 0;
}

/* 底部详情 */
.tracking-detail {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #F0F0F0;
}

.detail-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
}

.detail-content {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px solid #F0F0F0;
  font-size: 14px;
  color: #262626;
}

.detail-row:last-child {
  border-bottom: none;
}

.detail-label {
  width: 80px;
  font-weight: 500;
  color: #8C8C8C;
  flex-shrink: 0;
}

.status-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

@media (max-width: 1024px) {
  .tracking-main {
    grid-template-columns: 1fr;
  }

  .tracking-right {
    max-height: 300px;
  }
}
</style>