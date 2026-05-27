<template>
  <div class="order-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">订单管理</h2>
        <p class="page-desc">管理所有物流订单，进行分配、追踪和签收操作</p>
      </div>
      <div class="header-actions">
        <el-button type="primary" @click="showCreateDialog = true">
          <el-icon><Plus /></el-icon> 创建订单
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <div class="search-card">
      <el-form :model="searchForm" inline>
        <el-form-item label="订单号">
          <el-input v-model="searchForm.orderNo" placeholder="请输入订单号" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="收件人">
          <el-input v-model="searchForm.receiverName" placeholder="收件人姓名" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 140px;">
            <el-option label="全部" value="" />
            <el-option label="待分配" :value="0" />
            <el-option label="已分配" :value="1" />
            <el-option label="配送中" :value="2" />
            <el-option label="已完成" :value="3" />
            <el-option label="已取消" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 表格区 -->
    <div class="table-card">
      <el-table :data="orderList" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="orderNo" label="订单号" width="150">
          <template #default="{ row }">
            <span style="font-family: monospace; color: #1890FF;">{{ row.orderNo || '#' + row.id }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="receiverName" label="收件人" width="100" />
        <el-table-column prop="receiverPhone" label="收件电话" width="130" />
        <el-table-column prop="receiverAddress" label="收件地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="status-tag" :class="'status-' + row.status">
              {{ statusMap[row.status] || '未知' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="courierName" label="配送员" width="100" />
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="viewDetail(row)">详情</el-button>
            <el-button link type="primary" size="small" @click="editOrder(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="deleteOrder(row)">删除</el-button>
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
          @current-change="loadOrders"
        />
      </div>
    </div>

    <!-- 创建/编辑弹窗 -->
    <el-dialog
      v-model="showCreateDialog"
      :title="editingOrder ? '编辑订单' : '创建订单'"
      width="560px"
      destroy-on-close
    >
      <el-form :model="orderForm" :rules="orderRules" ref="orderFormRef" label-width="90px">
        <el-form-item label="收件人" prop="receiverName">
          <el-input v-model="orderForm.receiverName" placeholder="请输入收件人姓名" />
        </el-form-item>
        <el-form-item label="收件电话" prop="receiverPhone">
          <el-input v-model="orderForm.receiverPhone" placeholder="请输入收件人电话" />
        </el-form-item>
        <el-form-item label="收件地址" prop="receiverAddress">
          <el-input v-model="orderForm.receiverAddress" placeholder="请输入详细地址" />
        </el-form-item>
        <el-form-item label="寄件人" prop="senderName">
          <el-input v-model="orderForm.senderName" placeholder="请输入寄件人姓名" />
        </el-form-item>
        <el-form-item label="寄件电话" prop="senderPhone">
          <el-input v-model="orderForm.senderPhone" placeholder="请输入寄件人电话" />
        </el-form-item>
        <el-form-item label="寄件地址" prop="senderAddress">
          <el-input v-model="orderForm.senderAddress" placeholder="请输入寄件地址" />
        </el-form-item>
        <el-form-item label="包裹重量(kg)" prop="weight">
          <el-input-number v-model="orderForm.weight" :min="0.1" :step="0.5" :precision="1" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitOrder">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="showDetailDialog" title="订单详情" width="560px">
      <div v-if="detailOrder" class="detail-content">
        <div class="detail-row"><span class="detail-label">订单号</span><span>{{ detailOrder.orderNo || '#' + detailOrder.id }}</span></div>
        <div class="detail-row"><span class="detail-label">收件人</span><span>{{ detailOrder.receiverName }}</span></div>
        <div class="detail-row"><span class="detail-label">收件电话</span><span>{{ detailOrder.receiverPhone }}</span></div>
        <div class="detail-row"><span class="detail-label">收件地址</span><span>{{ detailOrder.receiverAddress }}</span></div>
        <div class="detail-row"><span class="detail-label">寄件人</span><span>{{ detailOrder.senderName }}</span></div>
        <div class="detail-row"><span class="detail-label">寄件电话</span><span>{{ detailOrder.senderPhone }}</span></div>
        <div class="detail-row"><span class="detail-label">寄件地址</span><span>{{ detailOrder.senderAddress }}</span></div>
        <div class="detail-row"><span class="detail-label">状态</span><span class="status-tag" :class="'status-' + detailOrder.status">{{ statusMap[detailOrder.status] }}</span></div>
        <div class="detail-row"><span class="detail-label">配送员</span><span>{{ detailOrder.courierName || '未分配' }}</span></div>
        <div class="detail-row"><span class="detail-label">创建时间</span><span>{{ detailOrder.createTime }}</span></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/index.js'

const loading = ref(false)
const submitting = ref(false)
const orderList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showCreateDialog = ref(false)
const showDetailDialog = ref(false)
const editingOrder = ref(null)
const detailOrder = ref(null)

const searchForm = reactive({
  orderNo: '', receiverName: '', status: null
})

const orderFormRef = ref(null)
const orderForm = reactive({
  receiverName: '', receiverPhone: '', receiverAddress: '',
  senderName: '', senderPhone: '', senderAddress: '', weight: 1.0
})

const orderRules = {
  receiverName: [{ required: true, message: '请输入收件人姓名', trigger: 'blur' }],
  receiverPhone: [{ required: true, message: '请输入收件人电话', trigger: 'blur' }],
  receiverAddress: [{ required: true, message: '请输入收件地址', trigger: 'blur' }],
  senderName: [{ required: true, message: '请输入寄件人姓名', trigger: 'blur' }],
  senderPhone: [{ required: true, message: '请输入寄件人电话', trigger: 'blur' }],
  senderAddress: [{ required: true, message: '请输入寄件地址', trigger: 'blur' }]
}

const statusMap = { 0: '待分配', 1: '已分配', 2: '配送中', 3: '已完成', 4: '已取消' }

async function loadOrders() {
  loading.value = true
  try {
    const params = { pageNum: currentPage.value, pageSize: pageSize.value }
    if (searchForm.status !== null && searchForm.status !== '') params.status = searchForm.status
    if (searchForm.orderNo) params.orderNo = searchForm.orderNo
    if (searchForm.receiverName) params.receiverName = searchForm.receiverName

    const res = await api.get('/orders', { params })
    if (res.code === 200) {
      orderList.value = (res.data && res.data.records) || res.data || []
      total.value = (res.data && res.data.total) || orderList.value.length
    } else {
      orderList.value = []
      total.value = 0
    }
  } catch {
    ElMessage.error('加载订单失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  loadOrders()
}

function handleReset() {
  searchForm.orderNo = ''
  searchForm.receiverName = ''
  searchForm.status = null
  handleSearch()
}

function viewDetail(row) {
  detailOrder.value = row
  showDetailDialog.value = true
}

function editOrder(row) {
  editingOrder.value = row
  Object.assign(orderForm, {
    receiverName: row.receiverName || '',
    receiverPhone: row.receiverPhone || '',
    receiverAddress: row.receiverAddress || '',
    senderName: row.senderName || '',
    senderPhone: row.senderPhone || '',
    senderAddress: row.senderAddress || '',
    weight: row.weight || 1.0
  })
  showCreateDialog.value = true
}

async function deleteOrder(row) {
  try {
    await ElMessageBox.confirm(`确定删除订单 ${row.orderNo || '#' + row.id}？`, '删除确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    const res = await api.delete(`/orders/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadOrders()
    }
  } catch {}
}

async function submitOrder() {
  const valid = await orderFormRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    let res
    if (editingOrder.value) {
      res = await api.put(`/orders/${editingOrder.value.id}`, orderForm)
    } else {
      res = await api.post('/orders', orderForm)
    }
    if (res.code === 200) {
      ElMessage.success(editingOrder.value ? '编辑成功' : '创建成功')
      showCreateDialog.value = false
      editingOrder.value = null
      resetForm()
      loadOrders()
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
  Object.assign(orderForm, {
    receiverName: '', receiverPhone: '', receiverAddress: '',
    senderName: '', senderPhone: '', senderAddress: '', weight: 1.0
  })
}

onMounted(() => { loadOrders() })
</script>

<style scoped>
.order-page {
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

.status-0 { background: rgba(217, 217, 217, 0.2); color: #8C8C8C; }
.status-1 { background: rgba(24, 144, 255, 0.1); color: #1890FF; }
.status-2 { background: rgba(250, 173, 20, 0.1); color: #FAAD14; }
.status-3 { background: rgba(82, 196, 26, 0.1); color: #52C41A; }
.status-4 { background: rgba(255, 77, 79, 0.1); color: #FF4D4F; }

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
</style>