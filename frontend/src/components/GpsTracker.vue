<template>
  <div class="gps-tracker" v-if="hasActiveOrder">
    <div class="gps-card">
      <div class="gps-header">
        <div class="gps-title">
          <el-icon :size="18" color="#1890FF"><Location /></el-icon>
          <span>实时位置追踪</span>
          <el-tag :type="gpsStatus === 'active' ? 'success' : gpsStatus === 'error' ? 'danger' : 'info'" size="small">
            {{ statusLabel }}
          </el-tag>
        </div>
      </div>
      <div class="gps-body">
        <div class="gps-info">
          <div class="info-item">
            <span class="label">纬度</span>
            <span class="value" v-if="currentPos">{{ currentPos.lat.toFixed(6) }}</span>
            <span class="value" v-else>--</span>
          </div>
          <div class="info-item">
            <span class="label">经度</span>
            <span class="value" v-if="currentPos">{{ currentPos.lng.toFixed(6) }}</span>
            <span class="value" v-else>--</span>
          </div>
          <div class="info-item">
            <span class="label">上报次数</span>
            <span class="value">{{ uploadCount }} 次</span>
          </div>
        </div>
        <div class="gps-controls">
          <el-button
            :type="tracking ? 'danger' : 'primary'"
            size="small"
            @click="toggleTracking"
          >
            {{ tracking ? '停止追踪' : '开始追踪' }}
          </el-button>
          <el-switch
            v-model="autoUpload"
            size="small"
            :disabled="!tracking"
            active-text="自动上报"
          />
        </div>
        <el-progress
          v-if="tracking && uploadCount > 0"
          :percentage="progressPercent"
          :stroke-width="4"
          :show-text="false"
          style="margin-top: 8px"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Location } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../api/index.js'

const props = defineProps({
  courierId: { type: Number, required: true },
  hasActiveOrder: { type: Boolean, default: false }
})

const gpsStatus = ref('idle')
const currentPos = ref(null)
const tracking = ref(false)
const autoUpload = ref(true)
const uploadCount = ref(0)
const lastUploadTime = ref(null)

let watchId = null
let uploadTimer = null

const statusLabel = computed(() => ({
  idle: '未启动',
  active: '运行中',
  error: '错误',
  denied: '权限拒绝'
}[gpsStatus.value] || '未知'))

const progressPercent = computed(() => {
  if (!lastUploadTime.value) return 0
  const elapsed = (Date.now() - lastUploadTime.value) / 1000
  return Math.min(100, (elapsed / 10) * 100)
})

function startTracking() {
  if (!navigator.geolocation) {
    gpsStatus.value = 'error'
    ElMessage.error('浏览器不支持地理位置')
    return
  }
  gpsStatus.value = 'active'
  tracking.value = true
  uploadCount.value = 0

  watchId = navigator.geolocation.watchPosition(
    (pos) => {
      const lat = pos.coords.latitude
      const lng = pos.coords.longitude
      currentPos.value = { lat, lng }
      gpsStatus.value = 'active'
      if (autoUpload.value) uploadLocation(lat, lng)
    },
    (err) => {
      gpsStatus.value = err.code === 1 ? 'denied' : 'error'
      console.error('GPS Error:', err.message)
    },
    { enableHighAccuracy: true, maximumAge: 5000, timeout: 10000 }
  )

  if (autoUpload.value) {
    uploadTimer = setInterval(() => {
      if (currentPos.value && gpsStatus.value === 'active') {
        uploadLocation(currentPos.value.lat, currentPos.value.lng)
      }
    }, 10000)
  }
}

function stopTracking() {
  if (watchId !== null) {
    navigator.geolocation.clearWatch(watchId)
    watchId = null
  }
  if (uploadTimer) {
    clearInterval(uploadTimer)
    uploadTimer = null
  }
  tracking.value = false
  gpsStatus.value = 'idle'
}

function toggleTracking() {
  tracking.value ? stopTracking() : startTracking()
}

async function uploadLocation(lat, lng) {
  try {
    await api.put(`/couriers/${props.courierId}/location`, { latitude: lat, longitude: lng })
    uploadCount.value++
    lastUploadTime.value = Date.now()
  } catch (e) {
    console.error('GPS 上报失败:', e)
  }
}

onMounted(() => {
  if (props.hasActiveOrder) startTracking()
})

onUnmounted(() => {
  stopTracking()
})
</script>

<style scoped>
.gps-tracker { margin-bottom: 16px; }

.gps-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.gps-header {
  padding: 12px 16px;
  border-bottom: 1px solid #F0F0F0;
  background: #FAFAFA;
}

.gps-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #262626;
}

.gps-body {
  padding: 16px;
}

.gps-info {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.label {
  font-size: 12px;
  color: #8C8C8C;
}

.value {
  font-size: 14px;
  font-weight: 500;
  color: #262626;
  font-family: monospace;
}

.gps-controls {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>