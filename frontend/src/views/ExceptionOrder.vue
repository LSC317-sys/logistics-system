<template>
  <div class="exception-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">异常订单</h2>
        <p class="page-desc">查看和处理所有异常订单</p>
      </div>
      <div class="header-actions">
        <el-button type="primary" :disabled="selectedIds.length === 0" @click="batchHandle">
          批量处理（{{ selectedIds.length }}）
        </el-button>
      </div>
    </div>

    <!-- 统计 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(255, 77, 79, 0.1);">
          <el-icon :size="24" color="#FF4D4F"><Warning /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">异常总数</div>
          <div class="stat-value">{{ stats.totalCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="24" color="#FAAD14"><Clock /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">待处理</div>
          <div class="stat-value" style="color: #FAAD14;">{{ stats.pendingCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(82, 196, 26, 0.1);">
          <el-icon :size="24" color="#52C41A"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">已处理</div>
          <div class="stat-value" style="color: #52C41A;">{{ stats.resolvedCount }}</div>
        </div>
      </div>
    </div>

    <!-- 搜索筛选 -->
    <div class="search-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="订单号">
          <el-input v-model="searchForm.orderNo" placeholder="请输入订单号" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="异常类型">
          <el-select v-model="searchForm.exceptionType" placeholder="全部" clearable style="width: 140px;">
            <el-option label="配送超时" value="timeout" />
            <el-option label="地址错误" value="address_error" />
            <el-option label="客户拒收" value="rejected" />
            <el-option label="包裹破损" value="damaged" />
            <el-option label="联系不上" value="unreachable" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="searchForm.handleStatus" placeholder="全部" clearable style="width: 120px;">
            <el-option label="待处理" :value="0" />
            <el-option label="已处理" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 表格 -->
    <div class="table-card">
      <el-table :data="exceptionList" v-loading="loading" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="orderNo" label="订单号" width="150">
          <template #default="{ row }">
            <span style="font-family: monospace; color: #1890FF;">{{ row.orderNo || '#' + row.orderId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="异常类型" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="exceptionTagType(row.exceptionType)">
              {{ exceptionTypeMap[row.exceptionType] || '其他' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="异常描述" min-width="180" show-overflow-tooltip />
        <el-table-column prop="receiverAddress" label="收件地址" min-width="150" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="status-tag" :class="'handle-' + row.handleStatus">
              {{ handleStatusMap[row.handleStatus] || '未知' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发生时间" width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="viewDetail(row)">详情</el-button>
            <el-button
              link
              type="primary"
              size="small"
              @click="handleException(row)"
              v-if="row.handleStatus === 0 || row.handleStatus === null"
            >
              处理
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="table-total">共 {{ total }} 条记录</div>
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSearch"
          @current-change="handleSearch"
        />
      </div>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog v-model="showDetailDialog" title="异常详情" width="520px">
      <div v-if="detailRecord" class="detail-content">
        <div class="detail-row"><span class="detail-label">订单号</span><span>{{ detailRecord.orderNo || '#' + detailRecord.orderId }}</span></div>
        <div class="detail-row"><span class="detail-label">异常类型</span><span>
          <el-tag size="small" :type="exceptionTagType(detailRecord.exceptionType)">{{ exceptionTypeMap[detailRecord.exceptionType] || '其他' }}</el-tag>
        </span></div>
        <div class="detail-row"><span class="detail-label">异常描述</span><span>{{ detailRecord.description }}</span></div>
        <div class="detail-row"><span class="detail-label">收件地址</span><span>{{ detailRecord.receiverAddress }}</span></div>
        <div class="detail-row"><span class="detail-label">发生时间</span><span>{{ detailRecord.createTime }}</span></div>
        <div class="detail-row"><span class="detail-label">处理状态</span><span class="status-tag" :class="'handle-' + detailRecord.handleStatus">{{ handleStatusMap[detailRecord.handleStatus] }}</span></div>
        <div class="detail-row" v-if="detailRecord.handleTime"><span class="detail-label">处理时间</span><span>{{ detailRecord.handleTime }}</span></div>
        <div class="detail-row" v-if="detailRecord.handleRemark"><span class="detail-label">处理备注</span><span>{{ detailRecord.handleRemark }}</span></div>
      </div>
    </el-dialog>

    <!-- 处理弹窗 -->
    <el-dialog v-model="showHandleDialog" title="处理异常" width="450px">
      <el-form :model="handleForm" label-width="90px">
        <el-form-item label="处理方式">
          <el-select v-model="handleForm.method" placeholder="请选择">
            <el-option label="重新派单" value="reassign" />
            <el-option label="联系客户" value="contact" />
            <el-option label="退回寄件" value="return" />
            <el-option label="确认丢失" value="lost" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理备注">
          <el-input v-model="handleForm.remark" type="textarea" :rows="3" placeholder="请输入处理备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showHandleDialog = false">取消</el-button>
        <el-button type="primary" :loading="handling" @click="confirmHandle">确认处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Warning, Clock, CircleCheck } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/index.js'

const loading = ref(false)
const handling = ref(false)
const exceptionList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const selectedIds = ref([])
const showDetailDialog = ref(false)
const showHandleDialog = ref(false)
const detailRecord = ref(null)
const currentHandleRecord = ref(null)

const searchForm = reactive({
  orderNo: '', exceptionType: null, handleStatus: null
})

const handleForm = reactive({
  method: '', remark: ''
})

const stats = reactive({
  totalCount: 0, pendingCount: 0, resolvedCount: 0
})

const exceptionTypeMap = {
  timeout: '配送超时', address_error: '地址错误', rejected: '客户拒收',
  damaged: '包裹破损', unreachable: '联系不上', other: '其他'
}

const handleStatusMap = { 0: '待处理', 1: '已处理' }

function exceptionTagType(type) {
  const map = { timeout: 'warning', address_error: 'danger', rejected: 'info', damaged: 'danger', unreachable: 'warning' }
  return map[type] || 'info'
}

async function loadExceptions() {
  loading.value = true
  try {
    const params = { pageNum: currentPage.value, pageSize: pageSize.value }
    if (searchForm.orderNo) params.orderNo = searchForm.orderNo
    if (searchForm.exceptionType) params.exceptionType = searchForm.exceptionType
    if (searchForm.handleStatus !== null && searchForm.handleStatus !== '') params.handleStatus = searchForm.handleStatus

    const res = await api.get('/exceptions', { params })
    if (res.code === 200) {
      exceptionList.value = (res.data && res.data.records) || res.data || []
      total.value = (res.data && res.data.total) || exceptionList.value.length
    } else {
      exceptionList.value = []
      total.value = 0
    }
    updateStats()
  } catch {
    exceptionList.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function updateStats() {
  const list = exceptionList.value
  stats.totalCount = total.value
  stats.pendingCount = list.filter(e => e.handleStatus === 0 || e.handleStatus === null).length
  stats.resolvedCount = list.filter(e => e.handleStatus === 1).length
}

function handleSearch() {
  currentPage.value = 1
  loadExceptions()
}

function handleReset() {
  searchForm.orderNo = ''
  searchForm.exceptionType = null
  searchForm.handleStatus = null
  handleSearch()
}

function viewDetail(row) {
  detailRecord.value = row
  showDetailDialog.value = true
}

function handleException(row) {
  currentHandleRecord.value = row
  handleForm.method = ''
  handleForm.remark = ''
  showHandleDialog.value = true
}

async function confirmHandle() {
  if (!handleForm.method) return ElMessage.warning('请选择处理方式')
  handling.value = true
  try {
    const res = await api.put(`/exceptions/${currentHandleRecord.value.id}/handle`, handleForm)
    if (res.code === 200) {
      ElMessage.success('处理成功')
      showHandleDialog.value = false
      loadExceptions()
    } else {
      ElMessage.error(res.message || '处理失败')
    }
  } catch {
    ElMessage.error('处理失败')
  } finally {
    handling.value = false
  }
}

async function batchHandle() {
  try {
    await ElMessageBox.confirm(`确定批量处理 ${selectedIds.value.length} 条异常记录？`, '批量处理', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await api.post('/exceptions/batch-handle', { ids: selectedIds.value })
    if (res.code === 200) {
      ElMessage.success('批量处理成功')
      loadExceptions()
    }
  } catch {}
}

function handleSelectionChange(rows) {
  selectedIds.value = rows.map(r => r.id)
}

onMounted(() => { loadExceptions() })
</script>

<style scoped>
.exception-page {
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
  grid-template-columns: repeat(3, 1fr);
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

/* 表格卡片 */
.table-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-top: 1px solid #F0F0F0;
}

.table-total {
  font-size: 14px;
  color: #8C8C8C;
}

.status-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.handle-0 { background: rgba(255, 77, 79, 0.1); color: #FF4D4F; }
.handle-1 { background: rgba(82, 196, 26, 0.1); color: #52C41A; }

/* 详情 */
.detail-content {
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

@media (max-width: 768px) {
  .stat-cards { grid-template-columns: 1fr; }
}
</style>