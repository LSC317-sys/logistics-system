<template>
  <div class="register-page">
    <div class="register-card">
      <div class="card-header">
        <h2>注册账号</h2>
        <p>创建您的 ExpressLog 账号</p>
      </div>

      <!-- 角色切换 -->
      <div class="role-tabs">
        <span class="role-tab" :class="{ active: regType === 'employee' }" @click="regType = 'employee'">员工注册</span>
        <span class="role-tab" :class="{ active: regType === 'customer' }" @click="regType = 'customer'">用户注册</span>
      </div>

      <el-form :model="registerForm" :rules="rules" ref="formRef" label-position="top" @keyup.enter="handleRegister">
        <!-- 员工注册：用户名 -->
        <el-form-item v-if="regType === 'employee'" label="用户名" prop="username">
          <el-input v-model="registerForm.username" placeholder="请输入用户名" size="large" :prefix-icon="User" />
        </el-form-item>

        <!-- 用户注册：手机号 -->
        <el-form-item v-if="regType === 'customer'" label="手机号" prop="phone">
          <el-input v-model="registerForm.phone" placeholder="请输入手机号" size="large" :prefix-icon="User" />
        </el-form-item>

        <!-- 用户注册：昵称 -->
        <el-form-item v-if="regType === 'customer'" label="昵称" prop="nickname">
          <el-input v-model="registerForm.nickname" placeholder="请输入昵称（选填）" size="large" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="registerForm.password"
            type="password"
            placeholder="请输入密码（至少6位）"
            size="large"
            show-password
            :prefix-icon="Lock"
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="registerForm.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            size="large"
            show-password
            :prefix-icon="Lock"
          />
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          class="register-btn"
          :loading="loading"
          @click="handleRegister"
        >
          注 册
        </el-button>
      </el-form>

      <div class="card-footer">
        <span>已有账号？</span>
        <router-link to="/login">立即登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '../api/index.js'
import { customerApi } from '../api/index.js'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const regType = ref('employee')

const registerForm = reactive({
  username: '',
  phone: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (_, value, cb) => {
        if (value !== registerForm.password) { cb(new Error('两次密码不一致')) } else { cb() }
      },
      trigger: 'blur'
    }
  ]
}

async function handleRegister() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    let res
    if (regType.value === 'customer') {
      res = await customerApi.register({
        phone: registerForm.phone,
        password: registerForm.password,
        nickname: registerForm.nickname || registerForm.phone
      })
    } else {
      res = await api.post('/auth/register', {
        username: registerForm.username,
        password: registerForm.password
      })
    }
    if (res.code === 200) {
      ElMessage.success('注册成功，请登录')
      router.push('/login')
    } else {
      ElMessage.error(res.message || '注册失败')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #F0F2F5;
  padding: 40px;
}

.register-card {
  width: 100%;
  max-width: 420px;
  background: #FFFFFF;
  border-radius: 8px;
  padding: 40px 32px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.card-header {
  text-align: center;
  margin-bottom: 32px;
}

.card-header h2 {
  font-size: 24px;
  font-weight: 600;
  color: #262626;
  margin: 0 0 8px;
}

.card-header p {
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

.register-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
  letter-spacing: 4px;
  margin-top: 8px;
}

.card-footer {
  text-align: center;
  margin-top: 24px;
  font-size: 14px;
  color: #8C8C8C;
}

.card-footer a {
  color: #1890FF;
  margin-left: 4px;
  text-decoration: none;
}

.card-footer a:hover {
  color: #096DD9;
}
</style>