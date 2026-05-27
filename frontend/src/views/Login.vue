<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <div class="brand-section">
      <div class="brand-content">
        <div class="brand-logo">
          <svg viewBox="0 0 48 48" width="48" height="48">
            <rect x="4" y="14" width="32" height="20" rx="3" fill="none" stroke="#FFFFFF" stroke-width="2"/>
            <circle cx="12" cy="36" r="5" fill="none" stroke="#FFFFFF" stroke-width="2"/>
            <circle cx="28" cy="36" r="5" fill="none" stroke="#FFFFFF" stroke-width="2"/>
            <path d="M12 34 Q12 26 20 24 Q28 22 28 34" fill="none" stroke="#FFFFFF" stroke-width="1.5"/>
          </svg>
        </div>
        <h1 class="brand-title">ExpressLog</h1>
        <p class="brand-desc">智能物流配送管理平台</p>
        <div class="brand-features">
          <div class="feature-item">
            <div class="feature-icon">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="rgba(255,255,255,0.85)" stroke-width="1.5">
                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/>
                <polyline points="22 4 12 14.01 9 11.01"/>
              </svg>
            </div>
            <span>实时轨迹追踪</span>
          </div>
          <div class="feature-item">
            <div class="feature-icon">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="rgba(255,255,255,0.85)" stroke-width="1.5">
                <rect x="3" y="3" width="18" height="18" rx="2"/>
                <line x1="3" y1="9" x2="21" y2="9"/>
                <line x1="9" y1="21" x2="9" y2="9"/>
              </svg>
            </div>
            <span>智能派单调度</span>
          </div>
          <div class="feature-item">
            <div class="feature-icon">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="rgba(255,255,255,0.85)" stroke-width="1.5">
                <polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>
              </svg>
            </div>
            <span>数据大屏分析</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧登录区 -->
    <div class="form-section">
      <div class="form-card">
        <div class="form-header">
          <h2>欢迎登录</h2>
          <p>请输入您的账号信息</p>
        </div>

        <!-- 角色切换 -->
        <div class="role-tabs">
          <span
            class="role-tab"
            :class="{ active: loginType === 'employee' }"
            @click="loginType = 'employee'"
          >员工登录</span>
          <span
            class="role-tab"
            :class="{ active: loginType === 'customer' }"
            @click="loginType = 'customer'"
          >用户登录</span>
        </div>

        <el-form :model="loginForm" :rules="rules" ref="formRef" class="login-form" @keyup.enter="handleLogin">
          <el-form-item :prop="loginType === 'customer' ? 'phone' : 'username'">
            <el-input
              v-if="loginType === 'customer'"
              v-model="loginForm.phone"
              placeholder="请输入手机号"
              size="large"
              :prefix-icon="User"
            />
            <el-input
              v-else
              v-model="loginForm.username"
              placeholder="工号 / 用户名"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="登录密码"
              size="large"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="rememberMe" size="small">记住我</el-checkbox>
            <router-link to="/register" class="register-link">注册账号</router-link>
          </div>

          <el-button
            type="primary"
            size="large"
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>
      </div>

      <div class="form-footer">
        <span>演示账号: admin / admin123</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'
import api from '../api/index.js'
import { authApi, customerApi } from '../api/index.js'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const rememberMe = ref(false)
const loginType = ref('employee')

const loginForm = reactive({
  username: '',
  phone: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  const field = loginType.value === 'customer' ? 'phone' : 'username'
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    let res
    if (loginType.value === 'customer') {
      res = await customerApi.login({
        phone: loginForm.phone,
        password: loginForm.password
      })
    } else {
      res = await authApi.login({
        username: loginForm.username,
        password: loginForm.password
      })
    }

    if (res.code === 200 && res.data) {
      const { token, refreshToken, userId, username, realName, role: respRole, phone, nickname } = res.data
      const userInfo = {
        id: userId,
        username: username || phone,
        realName,
        role: respRole || (loginType.value === 'customer' ? 'CUSTOMER' : null),
        phone,
        nickname
      }
      userStore.login(token, userInfo, refreshToken)

      ElMessage.success('登录成功')
      const role = userStore.role

      if (role === 'CUSTOMER') {
        router.push('/user')
      } else if (role === 'COURIER') {
        router.push('/courier/home')
      } else {
        router.push('/')
      }
    } else {
      ElMessage.error(res.message || '登录失败')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '登录失败，请检查账号密码')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* 左侧品牌区 */
.brand-section {
  flex: 1;
  background: linear-gradient(135deg, #001529 0%, #003a70 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

.brand-section::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(ellipse at 30% 50%, rgba(24, 144, 255, 0.15) 0%, transparent 60%);
}

.brand-content {
  position: relative;
  text-align: center;
  color: #FFFFFF;
  padding: 40px;
  max-width: 420px;
}

.brand-logo {
  margin-bottom: 24px;
}

.brand-title {
  font-size: 32px;
  font-weight: 700;
  margin: 0 0 8px;
  letter-spacing: 2px;
}

.brand-desc {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.65);
  margin: 0 0 40px;
}

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.75);
}

.feature-icon {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 右侧登录区 */
.form-section {
  width: 480px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #F0F2F5;
  padding: 40px;
}

.form-card {
  width: 100%;
  max-width: 400px;
  background: #FFFFFF;
  border-radius: 8px;
  padding: 40px 32px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.form-header {
  text-align: center;
  margin-bottom: 32px;
}

.form-header h2 {
  font-size: 24px;
  font-weight: 600;
  color: #262626;
  margin: 0 0 8px;
}

.form-header p {
  font-size: 14px;
  color: #8C8C8C;
  margin: 0;
}

.role-tabs {
  display: flex;
  background: #F0F2F5;
  border-radius: 6px;
  padding: 3px;
  margin-bottom: 20px;
}

.role-tab {
  flex: 1;
  text-align: center;
  padding: 8px 0;
  font-size: 14px;
  color: #595959;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}

.role-tab.active {
  background: #FFFFFF;
  color: #1890FF;
  font-weight: 500;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

.login-form :deep(.el-form-item) {
  margin-bottom: 24px;
}

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.register-link {
  font-size: 14px;
  color: #1890FF;
  text-decoration: none;
}

.register-link:hover {
  color: #096DD9;
}

.login-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
  letter-spacing: 4px;
}

.form-footer {
  margin-top: 24px;
  font-size: 13px;
  color: #BFBFBF;
}

@media (max-width: 768px) {
  .brand-section { display: none; }
  .form-section { width: 100%; }
}
</style>