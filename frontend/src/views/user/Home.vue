<template>
  <div class="user-home">
    <div class="home-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="logo-icon">
          <svg viewBox="0 0 48 48" width="48" height="48">
            <rect x="4" y="14" width="32" height="20" rx="3" fill="none" stroke="#FFFFFF" stroke-width="2"/>
            <circle cx="12" cy="36" r="5" fill="none" stroke="#FFFFFF" stroke-width="2"/>
            <circle cx="28" cy="36" r="5" fill="none" stroke="#FFFFFF" stroke-width="2"/>
            <path d="M12 34 Q12 26 20 24 Q28 22 28 34" fill="none" stroke="#FFFFFF" stroke-width="1.5"/>
          </svg>
        </div>
        <h1 class="title">ExpressLog</h1>
        <p class="subtitle">智能物流配送管理平台</p>
        <div class="user-bar" v-if="userStore.isLoggedIn">
          <span class="user-nickname">{{ userStore.customerName || '用户' }}</span>
          <span class="user-phone">{{ userStore.customerPhone || '未绑定手机' }}</span>
          <span class="logout-btn" @click="handleLogout">退出登录</span>
        </div>
      </div>
    </div>

    <div class="home-body">
      <router-link to="/user/create" class="menu-card">
        <div class="menu-icon" style="background: rgba(24, 144, 255, 0.1);">
          <el-icon :size="28" color="#1890FF"><Box /></el-icon>
        </div>
        <div class="menu-info">
          <span class="menu-title">寄快递</span>
          <span class="menu-desc">填写信息在线下单</span>
        </div>
        <el-icon :size="20" color="#BFBFBF"><ArrowRight /></el-icon>
      </router-link>

      <router-link to="/user/track" class="menu-card">
        <div class="menu-icon" style="background: rgba(82, 196, 26, 0.1);">
          <el-icon :size="28" color="#52C41A"><Search /></el-icon>
        </div>
        <div class="menu-info">
          <span class="menu-title">查快递</span>
          <span class="menu-desc">追踪包裹实时位置</span>
        </div>
        <el-icon :size="20" color="#BFBFBF"><ArrowRight /></el-icon>
      </router-link>

      <div class="menu-card" @click="showPhoneDialog = true">
        <div class="menu-icon" style="background: rgba(250, 173, 20, 0.1);">
          <el-icon :size="28" color="#FAAD14"><List /></el-icon>
        </div>
        <div class="menu-info">
          <span class="menu-title">我的订单</span>
          <span class="menu-desc">手机号查询全部订单</span>
        </div>
        <el-icon :size="20" color="#BFBFBF"><ArrowRight /></el-icon>
      </div>

      <router-link to="/user/profile" class="menu-card">
        <div class="menu-icon" style="background: rgba(114, 46, 209, 0.1);">
          <el-icon :size="28" color="#722ED1"><UserFilled /></el-icon>
        </div>
        <div class="menu-info">
          <span class="menu-title">个人中心</span>
          <span class="menu-desc">修改昵称与密码</span>
        </div>
        <el-icon :size="20" color="#BFBFBF"><ArrowRight /></el-icon>
      </router-link>
    </div>

    <!-- 手机号弹窗 -->
    <el-dialog v-model="showPhoneDialog" title="查询订单" width="400px" destroy-on-close>
      <el-input v-model="phone" placeholder="请输入手机号" size="large" @keyup.enter="searchByPhone" />
      <template #footer>
        <el-button @click="showPhoneDialog = false">取消</el-button>
        <el-button type="primary" @click="searchByPhone">查询</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Box, Search, List, ArrowRight, UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '../../store/user'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()
const showPhoneDialog = ref(false)
const phone = ref('')

function handleLogout() {
  userStore.logout()
  router.push('/login')
}

function searchByPhone() {
  if (!phone.value.trim()) {
    ElMessage.warning('请输入手机号')
    return
  }
  showPhoneDialog.value = false
  router.push(`/user/track?phone=${phone.value}`)
}
</script>

<style scoped>
.user-home {
  min-height: 100vh;
  background: #F0F2F5;
}

.home-header {
  background: linear-gradient(135deg, #001529 0%, #003a70 100%);
  color: #FFFFFF;
  padding: 40px 24px;
  position: relative;
  overflow: hidden;
}

.header-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: radial-gradient(ellipse at 70% 30%, rgba(24, 144, 255, 0.2) 0%, transparent 60%);
}

.header-content {
  position: relative;
  text-align: center;
}

.logo-icon {
  margin-bottom: 16px;
}

.title {
  font-size: 32px;
  font-weight: 700;
  margin: 0 0 8px;
}

.subtitle {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.65);
  margin: 0 0 24px;
}

.user-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  font-size: 14px;
}

.user-nickname {
  font-weight: 500;
}

.user-phone {
  color: rgba(255, 255, 255, 0.75);
}

.logout-btn {
  color: rgba(255, 255, 255, 0.75);
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 4px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  transition: all 0.2s ease;
}

.logout-btn:hover {
  background: rgba(255, 255, 255, 0.1);
}

.home-body {
  padding: 24px;
  max-width: 480px;
  margin: 0 auto;
}

.menu-card {
  display: flex;
  align-items: center;
  gap: 16px;
  background: #FFFFFF;
  border-radius: 8px;
  padding: 20px 24px;
  margin-bottom: 16px;
  text-decoration: none;
  color: #262626;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition: all 0.2s ease;
}

.menu-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.menu-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.menu-info {
  flex: 1;
  min-width: 0;
}

.menu-title {
  display: block;
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 4px;
}

.menu-desc {
  display: block;
  font-size: 13px;
  color: #8C8C8C;
}
</style>