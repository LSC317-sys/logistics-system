<template>
  <div class="customer-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">客户管理</h2>
        <p class="page-desc">管理所有客户信息，查看寄件历史与偏好</p>
      </div>
      <div class="header-actions">
        <el-button type="primary" @click="showCreateDialog = true">
          <el-icon><Plus /></el-icon> 添加客户
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选 -->
    <div class="search-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="客户名称">
          <el-input v-model="searchForm.name" placeholder="请输入名称" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="searchForm.phone" placeholder="请输入电话" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 统计 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(24, 144, 255, 0.1);">
          <el-icon :size="24" color="#1890FF"><UserFilled /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">总客户数</div>
          <div class="stat-value">{{ stats.totalCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(82, 196, 26, 0.1);">
          <el-icon :size="24" color="#52C41A"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">活跃客户</div>
          <div class="stat-value">{{ stats.activeCount }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="24" color="#FAAD14"><Box /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-label">总寄件数</div>
          <div class="stat-value">{{ stats.totalOrders }}</div>
        </div>
      </div>
    </div>

    <!-- 表格 -->
    <div class="table-card">
      <el-table :data="customerList" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="客户名称" width="120" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
        <el-table-column prop="defaultAddress" label="常用地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="寄件次数" width="100" sortable prop="orderCount">
          <template #default="{ row }">
            <span style="font-weight: 500;">{{ row.orderCount || 0 }} 次</span>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">
            {{ row.createTime || row.registerTime || '--' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="viewDetail(row)">详情</el-button>
            <el-button link type="primary" size="small" @click="editCustomer(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="deleteCustomer(row)">删除</el-button>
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
      :title="editingCustomer ? '编辑客户' : '添加客户'"
      width="500px"
      destroy-on-close
    >
      <el-form :model="customerForm" :rules="customerRules" ref="customerFormRef" label-width="90px">
        <el-form-item label="客户名称" prop="name">
          <el-input v-model="customerForm.name" placeholder="请输入客户名称" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="customerForm.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="customerForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="常用地址" prop="defaultAddress">
          <el-input v-model="customerForm.defaultAddress" placeholder="请输入常用地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="customerForm.remark" type="textarea" :rows="2" placeholder="备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCustomer">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="showDetailDialog" title="客户详情" width="500px">
      <div v-if="detailCustomer" class="detail-content">
        <div class="detail-row"><span class="detail-label">客户名称</span><span>{{ detailCustomer.name }}</span></div>
        <div class="detail-row"><span class="detail-label">联系电话</span><span>{{ detailCustomer.phone }}</span></div>
        <div class="detail-row"><span class="detail-label">邮箱</span><span>{{ detailCustomer.email || '--' }}</span></div>
        <div class="detail-row"><span class="detail-label">常用地址</span><span>{{ detailCustomer.defaultAddress || '--' }}</span></div>
        <div class="detail-row"><span class="detail-label">寄件次数</span><span>{{ detailCustomer.orderCount || 0 }} 次</span></div>
        <div class="detail-row"><span class="detail-label">注册时间</span><span>{{ detailCustomer.createTime || detailCustomer.registerTime || '--' }}</span></div>
        <div class="detail-row"><span class="detail-label">备注</span><span>{{ detailCustomer.remark || '--' }}</span></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus, UserFilled, CircleCheck, Box } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/index.js'

const loading = ref(false)
const submitting = ref(false)
const customerList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showCreateDialog = ref(false)
const showDetailDialog = ref(false)
const editingCustomer = ref(null)
const detailCustomer = ref(null)

const searchForm = reactive({
  name: '', phone: ''
})

const stats = reactive({
  totalCount: 0, activeCount: 0, totalOrders: 0
})

const customerFormRef = ref(null)
const customerForm = reactive({
  name: '', phone: '', email: '', defaultAddress: '', remark: ''
})

const customerRules = {
  name: [{ required: true, message: '请输入客户名称', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }],
  defaultAddress: [{ required: true, message: '请输入常用地址', trigger: 'blur' }]
}

async function loadCustomers() {
  loading.value = true
  try {
    const params = { pageNum: currentPage.value, pageSize: pageSize.value }
    if (searchForm.name) params.name = searchForm.name
    if (searchForm.phone) params.phone = searchForm.phone

    const res = await api.get('/user/customers', { params })
    if (res.code === 200) {
      customerList.value = (res.data && res.data.records) || res.data || []
      total.value = (res.data && res.data.total) || customerList.value.length
    } else {
      customerList.value = []
      total.value = 0
    }
    updateStats()
  } catch {
    customerList.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function updateStats() {
  const list = customerList.value
  stats.totalCount = total.value
  stats.activeCount = list.filter(c => c.orderCount > 0).length
  stats.totalOrders = list.reduce((sum, c) => sum + (c.orderCount || 0), 0)
}

function handleSearch() {
  currentPage.value = 1
  loadCustomers()
}

function handleReset() {
  searchForm.name = ''
  searchForm.phone = ''
  handleSearch()
}

function viewDetail(row) {
  detailCustomer.value = row
  showDetailDialog.value = true
}

function editCustomer(row) {
  editingCustomer.value = row
  Object.assign(customerForm, {
    name: row.name || '',
    phone: row.phone || '',
    email: row.email || '',
    defaultAddress: row.defaultAddress || '',
    remark: row.remark || ''
  })
  showCreateDialog.value = true
}

async function deleteCustomer(row) {
  try {
    await ElMessageBox.confirm(`确定删除客户 ${row.name}？`, '删除确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await api.delete(`/customers/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadCustomers()
    }
  } catch {}
}

async function submitCustomer() {
  const valid = await customerFormRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    let res
    if (editingCustomer.value) {
      res = await api.put(`/user/customers/${editingCustomer.value.id}`, customerForm)
    } else {
      res = await api.post('/user/customers', customerForm)
    }
    if (res.code === 200) {
      ElMessage.success(editingCustomer.value ? '编辑成功' : '添加成功')
      showCreateDialog.value = false
      editingCustomer.value = null
      resetForm()
      loadCustomers()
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
  Object.assign(customerForm, {
    name: '', phone: '', email: '', defaultAddress: '', remark: ''
  })
}

onMounted(() => { loadCustomers() })
</script>

<style scoped>
.customer-page {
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