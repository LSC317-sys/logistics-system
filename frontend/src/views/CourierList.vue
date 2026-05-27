<template>
  <div class="courier-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">配送员管理</h2>
        <p class="page-desc">管理配送员信息，分配任务和查看绩效</p>
      </div>
      <div class="header-actions">
        <el-button type="primary" @click="showCreateDialog = true">
          <el-icon><Plus /></el-icon> 添加配送员
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <div class="search-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="姓名/工号">
          <el-input v-model="searchForm.keyword" placeholder="姓名或工号搜索" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 120px;">
            <el-option label="全部" value="" />
            <el-option label="空闲" :value="1" />
            <el-option label="配送中" :value="2" />
            <el-option label="休息" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(24, 144, 255, 0.1);">
          <el-icon :size="24" color="#1890FF"><UserFilled /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">总配送员</div>
          <div class="stat-value">{{ stats.totalCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(82, 196, 26, 0.1);">
          <el-icon :size="24" color="#52C41A"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">空闲中</div>
          <div class="stat-value">{{ stats.idleCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="24" color="#FAAD14"><Clock /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">配送中</div>
          <div class="stat-value">{{ stats.busyCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(255, 77, 79, 0.1);">
          <el-icon :size="24" color="#FF4D4F"><Warning /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">今日异常</div>
          <div class="stat-value">{{ stats.todayExceptionCount }}</div>
        </div>
      </div>
    </div>

    <!-- 表格区 -->
    <div class="table-card">
      <el-table :data="courierList" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="工号" width="120">
          <template #default="{ row }">
            <span style="font-family: monospace; color: #1890FF;">{{ row.username }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span class="status-tag" :class="'status-' + row.status">
              {{ statusMap[row.status] || '未知' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="今日配送" width="100">
          <template #default="{ row }">
            <span style="font-weight: 500;">{{ row.todayDeliveryCount || 0 }} 单</span>
          </template>
        </el-table-column>
        <el-table-column label="总配送" width="100">
          <template #default="{ row }">
            <span style="color: #8C8C8C;">{{ row.totalDeliveryCount || 0 }} 单</span>
          </template>
        </el-table-column>
        <el-table-column prop="lastActiveTime" label="最后活跃" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="viewDetail(row)">详情</el-button>
            <el-button link type="primary" size="small" @click="editCourier(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="deleteCourier(row)">删除</el-button>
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

    <!-- 创建/编辑弹窗 -->
    <el-dialog
      v-model="showCreateDialog"
      :title="editingCourier ? '编辑配送员' : '添加配送员'"
      width="500px"
      destroy-on-close
    >
      <el-form :model="courierForm" :rules="courierRules" ref="courierFormRef" label-width="90px">
        <el-form-item label="工号" prop="username">
          <el-input v-model="courierForm.username" placeholder="请输入工号" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="courierForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="courierForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="密码" prop="password" v-if="!editingCourier">
          <el-input v-model="courierForm.password" type="password" placeholder="请输入登录密码" show-password />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="courierForm.status" placeholder="请选择状态">
            <el-option label="空闲" :value="1" />
            <el-option label="配送中" :value="2" />
            <el-option label="休息" :value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCourier">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="showDetailDialog" title="配送员详情" width="500px">
      <div v-if="detailCourier" class="detail-content">
        <div class="detail-row"><span class="detail-label">工号</span><span>{{ detailCourier.username }}</span></div>
        <div class="detail-row"><span class="detail-label">姓名</span><span>{{ detailCourier.realName }}</span></div>
        <div class="detail-row"><span class="detail-label">电话</span><span>{{ detailCourier.phone }}</span></div>
        <div class="detail-row"><span class="detail-label">状态</span><span class="status-tag" :class="'status-' + detailCourier.status">{{ statusMap[detailCourier.status] }}</span></div>
        <div class="detail-row"><span class="detail-label">今日配送</span><span>{{ detailCourier.todayDeliveryCount || 0 }} 单</span></div>
        <div class="detail-row"><span class="detail-label">总配送</span><span>{{ detailCourier.totalDeliveryCount || 0 }} 单</span></div>
        <div class="detail-row"><span class="detail-label">最后活跃</span><span>{{ detailCourier.lastActiveTime || '无记录' }}</span></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus, UserFilled, CircleCheck, Clock, Warning } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/index.js'

const loading = ref(false)
const submitting = ref(false)
const courierList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showCreateDialog = ref(false)
const showDetailDialog = ref(false)
const editingCourier = ref(null)
const detailCourier = ref(null)

const searchForm = reactive({
  keyword: '', status: null
})

const stats = ref({
  totalCount: 0, idleCount: 0, busyCount: 0, todayExceptionCount: 0
})

const courierFormRef = ref(null)
const courierForm = reactive({
  username: '', realName: '', phone: '', password: '', status: 1
})

const courierRules = {
  username: [{ required: true, message: '请输入工号', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const statusMap = { 1: '空闲', 2: '配送中', 3: '休息' }

async function loadCouriers() {
  loading.value = true
  try {
    const params = { pageNum: currentPage.value, pageSize: pageSize.value }
    if (searchForm.status !== null && searchForm.status !== '') params.status = searchForm.status
    if (searchForm.keyword) params.keyword = searchForm.keyword

    const res = await api.get('/couriers', { params })
    if (res.code === 200) {
      courierList.value = (res.data && res.data.records) || res.data || []
      total.value = (res.data && res.data.total) || courierList.value.length
      updateStats()
    } else {
      courierList.value = []
      total.value = 0
    }
  } catch {
    ElMessage.error('加载配送员失败')
  } finally {
    loading.value = false
  }
}

function updateStats() {
  const list = courierList.value
  stats.value.totalCount = list.length
  stats.value.idleCount = list.filter(c => c.status === 1).length
  stats.value.busyCount = list.filter(c => c.status === 2).length
  stats.value.todayExceptionCount = list.reduce((sum, c) => sum + (c.todayExceptionCount || 0), 0)
}

function handleSearch() {
  currentPage.value = 1
  loadCouriers()
}

function handleReset() {
  searchForm.keyword = ''
  searchForm.status = null
  handleSearch()
}

function viewDetail(row) {
  detailCourier.value = row
  showDetailDialog.value = true
}

function editCourier(row) {
  editingCourier.value = row
  Object.assign(courierForm, {
    username: row.username || '',
    realName: row.realName || '',
    phone: row.phone || '',
    status: row.status || 1
  })
  showCreateDialog.value = true
}

async function deleteCourier(row) {
  try {
    await ElMessageBox.confirm(`确定删除配送员 ${row.realName || row.username}？`, '删除确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await api.delete(`/couriers/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadCouriers()
    }
  } catch {}
}

async function submitCourier() {
  const valid = await courierFormRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    let res
    if (editingCourier.value) {
      const { password, ...updateData } = courierForm
      res = await api.put(`/couriers/${editingCourier.value.id}`, updateData)
    } else {
      res = await api.post('/couriers', courierForm)
    }
    if (res.code === 200) {
      ElMessage.success(editingCourier.value ? '编辑成功' : '添加成功')
      showCreateDialog.value = false
      editingCourier.value = null
      resetForm()
      loadCouriers()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

function resetForm() {
  Object.assign(courierForm, {
    username: '', realName: '', phone: '', password: '', status: 1
  })
}

onMounted(() => { loadCouriers() })
</script>

<style scoped>
.courier-page {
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

/* 统计卡片 */
.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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

/* 状态标签 */
.status-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.status-0 { background: rgba(82, 196, 26, 0.1); color: #52C41A; }
.status-1 { background: rgba(250, 173, 20, 0.1); color: #FAAD14; }
.status-2 { background: rgba(217, 217, 217, 0.2); color: #8C8C8C; }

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

@media (max-width: 1024px) {
  .stat-cards { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 640px) {
  .stat-cards { grid-template-columns: 1fr; }
}
</style>