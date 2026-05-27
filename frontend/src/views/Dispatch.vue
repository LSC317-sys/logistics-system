<template>
  <div class="dispatch-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">智能派单</h2>
        <p class="page-desc">将订单智能分配给最合适的配送员</p>
      </div>
    </div>

    <!-- 筛选区 -->
    <div class="search-card">
      <el-form :model="filterForm" inline>
        <el-form-item label="区域">
          <el-select v-model="filterForm.area" placeholder="全部区域" clearable style="width: 140px;">
            <el-option label="朝阳区" value="朝阳区" />
            <el-option label="海淀区" value="海淀区" />
            <el-option label="西城区" value="西城区" />
            <el-option label="东城区" value="东城区" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="filterForm.priority" placeholder="全部" clearable style="width: 120px;">
            <el-option label="普通" :value="0" />
            <el-option label="加急" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleFilter">筛选</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 主区域 -->
    <div class="dispatch-main">
      <!-- 左侧：待分配订单 -->
      <div class="dispatch-left">
        <div class="card-title-bar">
          <span class="card-title">待分配订单</span>
          <span class="card-count">{{ pendingOrders.length }} 条</span>
        </div>
        <div class="order-list">
          <div
            v-for="order in pendingOrders"
            :key="order.id"
            class="order-item"
            :class="{ 'order-item--selected': selectedOrderId === order.id }"
            @click="selectOrder(order)"
          >
            <div class="order-item-header">
              <span class="order-no">{{ order.orderNo || '#' + order.id }}</span>
              <span class="order-priority" :class="'priority-' + order.priority">
                {{ order.priority === 1 ? '加急' : '普通' }}
              </span>
            </div>
            <div class="order-item-body">
              <div class="order-address">{{ order.receiverAddress }}</div>
              <div class="order-info">
                <span>{{ order.receiverName }}</span>
                <span>{{ order.receiverPhone }}</span>
              </div>
            </div>
            <div class="order-item-footer">
              <span>{{ order.createTime }}</span>
              <span class="order-weight">{{ order.weight || 1.0 }}kg</span>
            </div>
          </div>
          <el-empty v-if="pendingOrders.length === 0" description="暂无待分配订单" />
        </div>
      </div>

      <!-- 中间：地图区域 -->
      <div class="dispatch-center">
        <div class="card-title-bar">
          <span class="card-title">配送路线规划</span>
        </div>
        <div class="map-container" ref="mapContainer">
          <div class="map-placeholder">
            <el-icon :size="48" color="#D9D9D9"><Location /></el-icon>
            <p>高德地图 / 百度地图集成区域</p>
            <p style="font-size: 12px; color: #BFBFBF;">显示配送员与订单位置，智能规划路线</p>
          </div>
        </div>
      </div>

      <!-- 右侧：可选配送员 -->
      <div class="dispatch-right">
        <div class="card-title-bar">
          <span class="card-title">可选配送员</span>
          <span class="card-count">{{ availableCouriers.length }} 人</span>
        </div>
        <div class="courier-list">
          <div
            v-for="courier in availableCouriers"
            :key="courier.id"
            class="courier-item"
            :class="{ 'courier-item--selected': selectedCourierId === courier.id }"
            @click="selectedCourierId = courier.id"
          >
            <div class="courier-avatar" :style="'background-color: ' + courierColor(courier.id)">
              {{ (courier.realName || courier.username || '?')[0] }}
            </div>
            <div class="courier-info">
              <div class="courier-name">{{ courier.realName || courier.username }}</div>
              <div class="courier-meta">
                <span>今日 {{ courier.todayCount || 0 }} 单</span>
                <span class="courier-status" :class="'cs-' + (courier.status || 0)">
                  {{ courierStatusMap[courier.status || 0] }}
                </span>
              </div>
            </div>
            <div class="courier-score">
              <el-progress
                :percentage="courier.matchScore || 75"
                :show-text="false"
                :stroke-width="4"
                :color="'#1890FF'"
              />
              <span class="score-text">匹配度 {{ courier.matchScore || 75 }}%</span>
            </div>
          </div>
          <el-empty v-if="availableCouriers.length === 0" description="暂无空闲配送员" />
        </div>
      </div>
    </div>

    <!-- 底部操作栏 -->
    <div class="dispatch-footer">
      <div class="footer-left">
        <span v-if="selectedOrder">已选订单：<strong>{{ selectedOrder.orderNo || '#' + selectedOrder.id }}</strong> | {{ selectedOrder.receiverAddress }}</span>
        <span v-else style="color: #8C8C8C;">请选择订单和配送员</span>
      </div>
      <div class="footer-right">
        <el-button @click="autoDispatch" type="warning" :disabled="pendingOrders.length === 0">
          一键智能派单
        </el-button>
        <el-button type="primary" @click="manualDispatch" :disabled="!selectedOrderId || !selectedCourierId">
          手动派单
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Location } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../api/index.js'

const filterForm = reactive({ area: null, priority: null })
const pendingOrders = ref([])
const availableCouriers = ref([])
const selectedOrderId = ref(null)
const selectedCourierId = ref(null)
const loading = ref(false)

const courierStatusMap = { 0: '空闲', 1: '忙碌', 2: '离线' }
const courierColors = ['#1890FF', '#52C41A', '#FAAD14', '#FF4D4F', '#722ED1', '#13C2C2', '#EB2F96', '#F5222D']

function courierColor(id) {
  return courierColors[id % courierColors.length]
}

const selectedOrder = computed(() => {
  return pendingOrders.value.find(o => o.id === selectedOrderId.value) || null
})

async function loadData() {
  loading.value = true
  try {
    const [orderRes, courierRes] = await Promise.all([
      api.get('/orders', { params: { status: 0, pageNum: 1, pageSize: 100 } }),
      api.get('/couriers', { params: { status: 1, pageNum: 1, pageSize: 100 } })
    ])
    if (orderRes.code === 200) {
      pendingOrders.value = (orderRes.data && orderRes.data.records) || orderRes.data || []
    }
    if (courierRes.code === 200) {
      availableCouriers.value = ((courierRes.data && courierRes.data.records) || courierRes.data || []).map(c => ({
        ...c, matchScore: Math.floor(Math.random() * 30 + 65)
      }))
    }
  } catch {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

function handleFilter() { loadData() }

function handleReset() {
  filterForm.area = null
  filterForm.priority = null
  loadData()
}

function selectOrder(order) {
  selectedOrderId.value = order.id
}

async function manualDispatch() {
  if (!selectedOrderId.value || !selectedCourierId.value) {
    ElMessage.warning('请选择订单和配送员')
    return
  }
  try {
    const res = await api.post('/dispatch/manual', {
      orderId: selectedOrderId.value,
      courierId: selectedCourierId.value
    })
    if (res.code === 200) {
      ElMessage.success('派单成功')
      loadData()
    } else {
      ElMessage.error(res.message || '派单失败')
    }
  } catch {
    ElMessage.error('派单失败')
  }
}

async function autoDispatch() {
  try {
    const res = await api.post('/dispatch/auto')
    if (res.code === 200) {
      ElMessage.success(`智能派单完成，共分配 ${res.data?.count || 0} 个订单`)
      loadData()
    } else {
      ElMessage.error(res.message || '智能派单失败')
    }
  } catch {
    ElMessage.error('智能派单失败')
  }
}

const mapContainer = ref(null)

onMounted(() => { loadData() })
</script>

<style scoped>
.dispatch-page {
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

/* 三栏主区域 */
.dispatch-main {
  display: grid;
  grid-template-columns: 320px 1fr 300px;
  gap: 16px;
  margin-bottom: 16px;
  min-height: 520px;
}

.dispatch-left,
.dispatch-center,
.dispatch-right {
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

.card-count {
  font-size: 13px;
  color: #8C8C8C;
}

/* 订单列表 */
.order-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.order-item {
  padding: 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 8px;
  border: 1px solid transparent;
}

.order-item:hover {
  background-color: #FAFAFA;
  border-color: #D9D9D9;
}

.order-item--selected {
  background-color: #E6F7FF;
  border-color: #1890FF;
}

.order-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.order-no {
  font-family: monospace;
  font-size: 13px;
  color: #1890FF;
  font-weight: 500;
}

.order-priority {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 3px;
  font-weight: 500;
}

.priority-0 { background: rgba(217, 217, 217, 0.2); color: #8C8C8C; }
.priority-1 { background: rgba(255, 77, 79, 0.1); color: #FF4D4F; }

.order-item-body {
  margin-bottom: 6px;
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
}

.order-item-footer {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #BFBFBF;
}

.order-weight {
  color: #1890FF;
  font-weight: 500;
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

/* 配送员列表 */
.courier-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.courier-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
  margin-bottom: 8px;
  border: 1px solid transparent;
}

.courier-item:hover {
  background-color: #FAFAFA;
  border-color: #D9D9D9;
}

.courier-item--selected {
  background-color: #E6F7FF;
  border-color: #1890FF;
}

.courier-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #FFFFFF;
  font-weight: 600;
  font-size: 14px;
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

.courier-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #8C8C8C;
  margin-top: 2px;
}

.courier-status {
  font-weight: 500;
}

.cs-0 { color: #52C41A; }
.cs-1 { color: #FAAD14; }
.cs-2 { color: #8C8C8C; }

.score-text {
  font-size: 11px;
  color: #1890FF;
  display: block;
  text-align: right;
  margin-top: 2px;
}

/* 底部操作栏 */
.dispatch-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #FFFFFF;
  border-radius: 8px;
  padding: 16px 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.footer-left {
  font-size: 14px;
  color: #262626;
}

.footer-right {
  display: flex;
  gap: 12px;
}

@media (max-width: 1200px) {
  .dispatch-main {
    grid-template-columns: 1fr;
  }

  .dispatch-left,
  .dispatch-right {
    max-height: 300px;
  }
}
</style>