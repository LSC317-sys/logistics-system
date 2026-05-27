<template>
  <div class="order-track">
    <div class="page-header">
      <div>
        <h2 class="page-title">查快递</h2>
        <p class="page-desc">查询订单状态与物流信息</p>
      </div>
    </div>

    <!-- 查询模式 -->
    <div class="search-card">
      <div class="search-section">
        <el-input
          v-model="orderNo"
          placeholder="输入订单号查询"
          size="large"
          class="search-input"
          @keyup.enter="searchByOrderNo"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" size="large" @click="searchByOrderNo" :loading="loading">查询</el-button>
      </div>
      <div class="divider">
        <span>或者</span>
      </div>
      <div class="search-section">
        <el-input
          v-model="phone"
          placeholder="输入手机号查全部订单"
          size="large"
          class="search-input"
          maxlength="11"
          @keyup.enter="searchByPhone"
        >
          <template #prefix>
            <el-icon><Phone /></el-icon>
          </template>
        </el-input>
        <el-button size="large" @click="searchByPhone" :loading="loading">查看我的订单</el-button>
      </div>
    </div>

    <!-- 列表模式 -->
    <div v-if="isListMode">
      <div class="list-header">
        <span class="list-count">共 {{ orders.length }} 条订单</span>
        <el-button link @click="isListMode = false">返回查询</el-button>
      </div>
      <div v-if="orders.length === 0" class="empty-card">
        <el-empty description="暂无订单记录" />
      </div>
      <div v-else class="order-cards">
        <router-link
          v-for="order in orders"
          :key="order.id"
          :to="'/user/order/' + order.orderNo"
          class="order-card"
        >
          <div class="order-card-header">
            <span class="order-no">{{ order.orderNo }}</span>
            <el-tag :type="statusTagType(order.status)" size="small">{{ statusText(order.status) }}</el-tag>
          </div>
          <div class="order-card-body">
            <div class="order-route">
              <span class="route-from">{{ order.senderName }}</span>
              <el-icon color="#BFBFBF"><ArrowRight /></el-icon>
              <span class="route-to">{{ order.receiverName }}</span>
            </div>
            <div class="order-info">
              <span class="goods">{{ order.goodsName || '未填写' }}</span>
              <span class="time">{{ order.createTime }}</span>
            </div>
          </div>
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, Phone, ArrowRight } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../../api/index.js'

const route = useRoute()
const router = useRouter()
const orderNo = ref('')
const phone = ref('')
const loading = ref(false)
const isListMode = ref(false)
const orders = ref([])

const statusMap = { 1: '待取件', 2: '配送中', 3: '已签收', 4: '异常' }
const statusTagMap = { 1: 'warning', 2: '', 3: 'success', 4: 'danger' }

function statusText(s) { return statusMap[s] || '未知' }
function statusTagType(s) { return statusTagMap[s] || 'info' }

async function searchByOrderNo() {
  if (!orderNo.value.trim()) {
    ElMessage.warning('请输入订单号')
    return
  }
  router.push('/user/order/' + orderNo.value)
}

async function searchByPhone() {
  if (!phone.value.trim()) {
    ElMessage.warning('请输入手机号')
    return
  }
  loading.value = true
  try {
    const res = await api.get('/orders', { params: { receiverPhone: phone.value, pageNum: 1, pageSize: 100 } })
    if (res.code === 200) {
      orders.value = (res.data && res.data.records) || res.data || []
      isListMode.value = true
    } else {
      orders.value = []
      ElMessage.warning('未找到订单')
    }
  } catch {
    orders.value = []
    ElMessage.error('查询失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  const phoneParam = route.query.phone
  if (phoneParam) {
    phone.value = phoneParam
    searchByPhone()
  }
})
</script>

<style scoped>
.order-track { max-width: 100%; }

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

.search-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 32px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  margin-bottom: 24px;
}

.search-section {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-input {
  flex: 1;
}

.divider {
  display: flex;
  align-items: center;
  margin: 24px 0;
  color: #8C8C8C;
  font-size: 14px;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #F0F0F0;
}

.divider span {
  padding: 0 16px;
}

.list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.list-count {
  font-size: 14px;
  color: #8C8C8C;
}

.empty-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 60px 0;
}

.order-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.order-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 20px;
  text-decoration: none;
  color: #262626;
  transition: all 0.2s ease;
}

.order-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.order-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.order-no {
  font-size: 15px;
  font-weight: 600;
}

.order-card-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.order-route {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.route-from, .route-to {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-info {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: #8C8C8C;
}

.goods {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>