<template>
  <div class="track-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2 class="page-title">实时轨迹追踪</h2>
      <p class="page-desc">查看配送员实时位置与历史轨迹</p>
    </div>

    <!-- 筛选搜索区 -->
    <div class="filter-bar">
      <div class="filter-input-wrapper">
        <el-select
          v-model="selectedOrderNo"
          placeholder="选择配送中订单"
          filterable
          clearable
          size="default"
          class="order-select"
          :loading="ordersLoading"
          @change="onOrderSelect"
        >
          <el-option
            v-for="o in deliveringOrders"
            :key="o.orderNo"
            :label="`${o.orderNo} → ${o.receiverAddress || '未知目的地'}`"
            :value="o.orderNo"
          />
        </el-select>
      </div>
      <el-button type="primary" @click="refreshTrack" :disabled="!selectedOrderNo">刷新轨迹</el-button>
    </div>

    <!-- 空状态：未选择订单 -->
    <div class="map-wrapper" v-if="!currentOrderNo">
      <div class="map-placeholder">
        <svg viewBox="0 0 80 80" width="80" height="80" fill="none">
          <circle cx="40" cy="40" r="36" stroke="#E8E8E8" stroke-width="2" stroke-dasharray="6 4"/>
          <path d="M40 16c-9.94 0-18 8.06-18 18 0 13.5 18 30 18 30s18-16.5 18-30c0-9.94-8.06-18-18-18zm0 24.5a6.5 6.5 0 1 1 0-13 6.5 6.5 0 0 1 0 13z" fill="#D9D9D9"/>
        </svg>
        <p class="placeholder-text">选择配送中订单并点击「刷新轨迹」查看配送员位置</p>
      </div>
    </div>

    <!-- 地图区域（选定订单后显示） -->
    <div class="map-wrapper" v-else>
      <div id="track-map" class="map-container"></div>

      <!-- 底部状态栏 -->
      <div class="track-status-bar">
        <div class="status-left">
          <span class="courier-label" v-if="courierInfo">配送员 #{{ courierInfo.id }} <template v-if="courierInfo.name">{{ courierInfo.name }}</template></span>
          <template v-if="courierOnline">
            <span class="status-online">在线</span>
            <span class="status-coords">{{ courierInfo.position }}</span>
          </template>
          <template v-else>
            <el-icon class="loading-icon" :size="14"><Loading /></el-icon>
            <span class="status-waiting">等待配送员上线...</span>
          </template>
        </div>
        <div class="status-right">
          <span class="latest-coord" v-if="latestCoord">最新坐标 {{ latestCoord }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { orderApi } from '@/api/index.js'

const selectedOrderNo = ref('')
const deliveringOrders = ref([])
const ordersLoading = ref(false)
const selectedOrder = ref(null)
const currentOrderNo = ref('')
const courierInfo = ref(null)
const courierOnline = ref(false)
const latestCoord = ref('')

const AMAP_KEY = '426c75a0951172d386fed52e9100086f'

let map = null
let ws = null
let courierMarker = null
let startMarker = null
let startLabel = null
let endMarker = null
let endLabel = null
let routePolyline = null

function loadAMapScript() {
  return new Promise((resolve, reject) => {
    if (window.AMap) { resolve(); return }
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=1.4.15&key=${AMAP_KEY}&plugin=AMap.Geocoder`
    script.onload = () => resolve()
    script.onerror = () => reject(new Error('高德地图加载失败'))
    document.head.appendChild(script)
  })
}

function clearMap() {
  if (courierMarker) { map.remove(courierMarker); courierMarker = null }
  if (startMarker) { map.remove(startMarker); startMarker = null }
  if (startLabel) { map.remove(startLabel); startLabel = null }
  if (endMarker) { map.remove(endMarker); endMarker = null }
  if (endLabel) { map.remove(endLabel); endLabel = null }
  if (routePolyline) { map.remove(routePolyline); routePolyline = null }
}

function destroyMap() {
  closeWebSocket()
  if (map) { map.destroy(); map = null }
}

function placeEndMarker(lng, lat, label) {
  const endPos = [lng, lat]
  endMarker = new window.AMap.Marker({
    position: endPos,
    content: `<div style="width:12px;height:12px;border-radius:50%;
      background:#FF4D4F;border:2px solid #fff;
      box-shadow:0 1px 4px rgba(255,77,79,0.5);"></div>`,
    offset: new window.AMap.Pixel(-8, -8)
  })
  map.add(endMarker)

  endLabel = new window.AMap.Text({
    text: label || '目的地',
    position: endPos,
    offset: new window.AMap.Pixel(12, -8),
    style: {
      'font-size': '13px',
      'font-weight': 'bold',
      'color': '#FF4D4F',
      'background': 'rgba(255,255,255,0.85)',
      'padding': '2px 8px',
      'border-radius': '4px',
      'white-space': 'nowrap'
    }
  })
  map.add(endLabel)
}

function addEndMarker(order) {
  const doGeocode = () => {
    const geocoder = new window.AMap.Geocoder()
    geocoder.getLocation(order.receiverAddress, (status, result) => {
      if (status === 'complete' && result.info === 'OK') {
        const loc = result.geocodes[0].location
        placeEndMarker(loc.lng, loc.lat, order.receiverAddress)
      }
    })
  }

  if (window.AMap.Geocoder) {
    doGeocode()
  } else {
    window.AMap.plugin('AMap.Geocoder', () => { doGeocode() })
  }
}

async function loadDeliveringOrders() {
  ordersLoading.value = true
  try {
    const res = await orderApi.list({ status: 2 })
    deliveringOrders.value = res.data.records || []
  } catch {
    deliveringOrders.value = []
  } finally {
    ordersLoading.value = false
  }
}

function onOrderSelect(val) {
  if (!val) {
    selectedOrder.value = null
    currentOrderNo.value = ''
    destroyMap()
  }
}

async function refreshTrack() {
  if (!selectedOrderNo.value) { ElMessage.warning('请选择配送中订单'); return }

  const orderObj = deliveringOrders.value.find(o => o.orderNo === selectedOrderNo.value)
  if (!orderObj) { ElMessage.error('未找到该订单'); return }

  try {
    const res = await orderApi.getById(orderObj.id)
    if (res.code !== 200) {
      ElMessage.error(res.message || '订单不存在')
      return
    }
    const order = res.data
    selectedOrder.value = order
    currentOrderNo.value = order.orderNo
    latestCoord.value = ''
    courierOnline.value = false
    // 从订单数据中立即展示配送员信息
    if (order.courierId) {
      courierInfo.value = { id: order.courierId, name: order.courierName || '', position: '' }
    } else {
      courierInfo.value = null
    }

    // 加载地图 SDK
    await loadAMapScript()

    // 销毁旧地图
    destroyMap()

    // 等待 DOM 渲染
    await nextTick()

    // 初始化地图
    map = new window.AMap.Map('track-map', {
      zoom: 8,
      resizeEnable: true
    })

    // 起点标记：蓝色三角形 + 城市名标签
    if (order.senderLng && order.senderLat) {
      const startPos = [order.senderLng, order.senderLat]

      startMarker = new window.AMap.Marker({
        position: startPos,
        content: `<div style="width:0;height:0;border-left:8px solid transparent;
          border-right:8px solid transparent;border-bottom:16px solid #1890FF;
          filter:drop-shadow(0 1px 3px rgba(24,144,255,0.4));"></div>`,
        offset: new window.AMap.Pixel(-8, -16)
      })
      map.add(startMarker)

      const cityName = order.senderAddress || '起点'
      startLabel = new window.AMap.Text({
        text: cityName,
        position: startPos,
        offset: new window.AMap.Pixel(12, -20),
        style: {
          'font-size': '13px',
          'font-weight': 'bold',
          'color': '#1890FF',
          'background': 'rgba(255,255,255,0.85)',
          'padding': '2px 8px',
          'border-radius': '4px',
          'white-space': 'nowrap'
        }
      })
      map.add(startLabel)

      map.setCenter(startPos)
    }

    // 终点标记：红色圆点 + 地址标签（优先数据库坐标，其次前端地理编码）
    if (order.receiverLng && order.receiverLat) {
      placeEndMarker(order.receiverLng, order.receiverLat, order.receiverAddress || '目的地')
    } else if (order.receiverAddress) {
      addEndMarker(order)
    }

    // 连接 WebSocket
    connectWebSocket(order.orderNo)
  } catch (e) {
    ElMessage.error('获取订单信息失败')
  }
}

function connectWebSocket(orderNo) {
  closeWebSocket()
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
  const host = location.host
  ws = new WebSocket(`${protocol}://${host}/ws/track?orderNo=${orderNo}`)

  ws.onopen = () => {}

  ws.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      handleWsMessage(data)
    } catch {}
  }

  ws.onclose = () => { courierOnline.value = false }
  ws.onerror = () => { courierOnline.value = false }
}

function handleWsMessage(data) {
  if (data.type === 'orderInfo' || data.orderNo) {
    if (data.courierId) {
      courierInfo.value = { id: data.courierId, name: data.courierName || '', position: '' }
    }
    if (data.path && data.path.length >= 2) {
      drawRoute(data.path)
    }
    if (data.currentPosition) {
      updateCourierPosition(
        data.currentPosition.longitude,
        data.currentPosition.latitude,
        data.courierName || ''
      )
    }
  }

  if (data.type === 'position') {
    courierOnline.value = true
    if (data.courierId) {
      courierInfo.value = {
        id: data.courierId,
        name: data.courierName || '',
        position: `经度${data.longitude?.toFixed(6)} 纬度${data.latitude?.toFixed(6)}`
      }
    }
    if (data.longitude && data.latitude) {
      updateCourierPosition(data.longitude, data.latitude, data.courierName)
      latestCoord.value = `${data.longitude?.toFixed(6)}, ${data.latitude?.toFixed(6)}`
    }
  }
}

function updateCourierPosition(lng, lat, name) {
  if (!map) return
  if (courierMarker) {
    courierMarker.setPosition([lng, lat])
  } else {
    courierMarker = new window.AMap.Marker({
      position: [lng, lat],
      content: `<div style="width:28px;height:28px;border-radius:50%;
        background:#1890FF;display:flex;align-items:center;justify-content:center;
        box-shadow:0 2px 10px rgba(24,144,255,0.5);">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="white">
          <path d="M20 8h-3V4H3c-1.1 0-2 .9-2 2v11h2c0 1.66 1.34 3 3 3s3-1.34 3-3h6c0 1.66 1.34 3 3 3s3-1.34 3-3h2v-5l-3-4zM6 18.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zm13.5-9l1.96 2.5H17V9.5h2.5zm-1.5 9c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z"/>
        </svg></div>`,
      offset: new window.AMap.Pixel(-14, -14)
    })
    if (name) courierMarker.setTitle(name)
    map.add(courierMarker)
  }
  map.setCenter([lng, lat])
}

function drawRoute(path) {
  if (!map) return
  if (routePolyline) { map.remove(routePolyline); routePolyline = null }
  routePolyline = new window.AMap.Polyline({
    path,
    strokeColor: '#1890FF',
    strokeWeight: 3,
    strokeStyle: 'dashed',
    strokeOpacity: 0.8,
    lineJoin: 'round'
  })
  map.add(routePolyline)

  const allPoints = path.map(p => new window.AMap.LngLat(p[0], p[1]))
  if (startMarker) allPoints.push(startMarker.getPosition())
  if (endMarker) allPoints.push(endMarker.getPosition())
  map.setFitView(allPoints, false, [80, 80, 80, 80])
}

function closeWebSocket() {
  if (ws) { ws.close(); ws = null }
}

onMounted(() => {
  loadDeliveringOrders()
})
</script>

<style scoped>
.track-page {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.page-header {
  margin-bottom: 20px;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  color: #262626;
  margin: 0 0 6px 0;
}

.page-desc {
  font-size: 14px;
  color: #8C8C8C;
  margin: 0;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #fff;
  border: 1px solid #F0F0F0;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
  flex-shrink: 0;
}

.filter-input-wrapper {
  flex: 1;
  max-width: 520px;
}

.order-select {
  width: 100%;
}

.map-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #F0F0F0;
  background: #fff;
}

/* 空状态 */
.map-placeholder {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  min-height: 400px;
}

.placeholder-text {
  font-size: 14px;
  color: #BFBFBF;
}

.map-container {
  flex: 1;
  min-height: 400px;
}

.track-status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #FAFAFA;
  border-top: 1px solid #F0F0F0;
  flex-shrink: 0;
}

.status-left {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #595959;
}

.courier-label {
  font-weight: 600;
  color: #262626;
}

.status-online {
  color: #52C41A;
  font-size: 12px;
  padding: 1px 6px;
  background: rgba(82,196,26,0.1);
  border-radius: 4px;
}

.status-coords {
  color: #8C8C8C;
}

.loading-icon {
  animation: spin 1s linear infinite;
  color: #BFBFBF;
}

.status-waiting {
  color: #8C8C8C;
}

.status-right {
  font-size: 13px;
  color: #8C8C8C;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>