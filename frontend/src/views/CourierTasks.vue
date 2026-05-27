<template>
  <div class="tasks-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">我的任务</h2>
        <p class="page-desc">配送员：{{ overview.courier?.name || '' }}</p>
      </div>
    </div>

    <!-- 状态筛选 -->
    <div class="filter-card">
      <el-radio-group v-model="filterStatus" size="default" @change="loadTasks">
        <el-radio-button :value="null">全部</el-radio-button>
        <el-radio-button :value="1">待取件</el-radio-button>
        <el-radio-button :value="2">配送中</el-radio-button>
        <el-radio-button :value="3">已签收</el-radio-button>
        <el-radio-button :value="4">异常</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 任务列表 -->
    <div v-if="tasks.length > 0" class="task-cards">
      <div v-for="order in tasks" :key="order.id" class="task-card">
        <div class="task-card-header">
          <span class="order-no">运单号: {{ order.orderNo || '#' + order.id }}</span>
          <el-tag :type="statusTagType(order.status)" size="small">{{ statusText(order.status) }}</el-tag>
        </div>
        <div class="task-card-body">
          <div class="task-info-item">
            <span class="info-icon"><el-icon color="#8C8C8C"><Box /></el-icon></span>
            <span>{{ order.goodsName || '普通商品' }}</span>
          </div>
          <div class="task-route">
            <span class="route-addr" :title="order.pickupAddress || order.senderAddress">
              <el-icon color="#FAAD14"><MapLocation /></el-icon> {{ order.pickupAddress || order.senderAddress || '发货地' }}
            </span>
            <span class="route-arrow">→</span>
            <span class="route-addr" :title="order.receiverAddress">
              <el-icon color="#52C41A"><LocationFilled /></el-icon> {{ order.receiverAddress || '收货地' }}
            </span>
          </div>
          <div class="task-info-item">
            <span class="info-icon"><el-icon color="#8C8C8C"><User /></el-icon></span>
            <span>{{ order.receiverName }} {{ order.receiverPhone }}</span>
          </div>
        </div>
        <div class="task-card-footer">
          <span class="task-time">{{ order.createTime }}</span>
          <div class="task-actions">
            <template v-if="order.status === 1">
              <el-button type="warning" size="small" @click="pickup(order)">取件出发</el-button>
            </template>
            <template v-if="order.status === 2">
              <el-button type="primary" size="small" @click="complete(order)">确认签收</el-button>
              <el-button type="danger" size="small" @click="reportException(order)">异常上报</el-button>
            </template>
          </div>
        </div>
      </div>
    </div>

    <el-empty v-else description="暂无任务" />

    <!-- 异常弹窗 -->
    <el-dialog v-model="showExceptionDialog" title="异常上报" width="450px" destroy-on-close>
      <el-form :model="exceptionForm" label-width="90px">
        <el-form-item label="异常类型" required>
          <el-select v-model="exceptionForm.type" placeholder="选择类型" style="width:100%">
            <el-option label="地址错误" value="address_error" />
            <el-option label="客户拒收" value="rejected" />
            <el-option label="联系不上" value="unreachable" />
            <el-option label="物品损坏" value="damaged" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注说明">
          <el-input v-model="exceptionForm.remark" type="textarea" :rows="3" placeholder="请描述异常情况" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showExceptionDialog = false">取消</el-button>
        <el-button type="primary" :loading="exceptionSubmitting" @click="submitException">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Box, MapLocation, LocationFilled, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../api/index.js'

const tasks = ref([])
const filterStatus = ref(null)
const overview = reactive({ courier: null })

const showExceptionDialog = ref(false)
const exceptionSubmitting = ref(false)
const currentExceptionOrder = ref(null)
const exceptionForm = reactive({ type: '', remark: '' })

const statusMap = { 1: '待取件', 2: '配送中', 3: '已签收', 4: '异常' }
const statusTagMap = { 1: 'warning', 2: '', 3: 'success', 4: 'danger' }

function statusText(s) { return statusMap[s] || '未知' }
function statusTagType(s) { return statusTagMap[s] || 'info' }

async function loadTasks() {
  try {
    const params = {}
    if (filterStatus.value) params.status = filterStatus.value
    const res = await api.get('/courier/tasks', { params })
    if (res.code === 200) {
      tasks.value = res.data || []
    }
  } catch (e) {
    console.error('加载失败', e)
  }
}

async function loadOverview() {
  try {
    const res = await api.get('/courier/overview')
    if (res.code === 200 && res.data) {
      overview.courier = res.data.courier || null
    }
  } catch {}
}

async function pickup(order) {
  try {
    const res = await api.put(`/orders/${order.id}/status`, { status: 2 })
    if (res.code === 200) {
      ElMessage.success('状态已更新为配送中')
      loadTasks()
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

async function complete(order) {
  try {
    const res = await api.put(`/orders/${order.id}/status`, { status: 3 })
    if (res.code === 200) {
      ElMessage.success('签收成功')
      loadTasks()
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

function reportException(order) {
  currentExceptionOrder.value = order
  exceptionForm.type = ''
  exceptionForm.remark = ''
  showExceptionDialog.value = true
}

async function submitException() {
  if (!exceptionForm.type) {
    ElMessage.warning('请选择异常类型')
    return
  }
  exceptionSubmitting.value = true
  try {
    const res = await api.put(`/orders/${currentExceptionOrder.value.id}/status`, {
      status: 4,
      exceptionType: exceptionForm.type,
      remark: exceptionForm.remark
    })
    if (res.code === 200) {
      ElMessage.success('异常上报成功')
      showExceptionDialog.value = false
      loadTasks()
    }
  } catch {
    ElMessage.error('上报失败')
  } finally {
    exceptionSubmitting.value = false
  }
}

onMounted(() => {
  loadOverview()
  loadTasks()
})
</script>

<style scoped>
.tasks-page { max-width: 100%; }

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

.filter-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 16px 20px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.task-cards {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.task-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  transition: all 0.2s ease;
}

.task-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.task-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid #F0F0F0;
}

.order-no {
  font-size: 15px;
  font-weight: 600;
  color: #262626;
}

.task-card-body {
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.task-info-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #595959;
}

.info-icon {
  width: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.task-route {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: #FAFAFA;
  border-radius: 6px;
  font-size: 13px;
}

.route-addr {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #595959;
  display: flex;
  align-items: center;
  gap: 4px;
}

.route-arrow {
  color: #BFBFBF;
  font-weight: bold;
  flex-shrink: 0;
}

.task-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-top: 1px solid #F0F0F0;
  background: #FAFAFA;
}

.task-time {
  font-size: 13px;
  color: #8C8C8C;
}

.task-actions {
  display: flex;
  gap: 8px;
}
</style>