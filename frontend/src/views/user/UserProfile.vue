<template>
  <div class="profile-page">
    <div class="page-header">
      <el-button type="text" @click="$router.back()" class="back-btn">
        <el-icon><ArrowLeft /></el-icon>
        返回
      </el-button>
      <h2>个人中心</h2>
    </div>

    <!-- 基本信息卡片 -->
    <div class="info-card">
      <div class="card-title">基本信息</div>
      <el-form :model="profileForm" :rules="profileRules" ref="profileRef" label-width="80px">
        <el-form-item label="手机号">
          <el-input :model-value="phone" disabled />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="profileForm.nickname" placeholder="请输入昵称" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="profileLoading" @click="saveProfile">保存</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 修改密码卡片 -->
    <div class="info-card">
      <div class="card-title">修改密码</div>
      <el-form :model="passwordForm" :rules="passwordRules" ref="passwordRef" label-width="80px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码（至少6位）" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="passwordLoading" @click="changePassword">修改密码</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { customerApi } from '@/api/index.js'

const userStore = useUserStore()

const phone = computed(() => userStore.customerPhone || '')
const currentNickname = computed(() => userStore.customerName || '')

// 基本信息
const profileRef = ref(null)
const profileLoading = ref(false)
const profileForm = reactive({
  nickname: currentNickname.value
})
const profileRules = {
  nickname: [{ max: 20, message: '昵称最多20个字符', trigger: 'blur' }]
}

async function saveProfile() {
  const valid = await profileRef.value?.validate().catch(() => false)
  if (!valid) return
  profileLoading.value = true
  try {
    const res = await customerApi.updateProfile({ nickname: profileForm.nickname })
    if (res.code === 200) {
      userStore.updateUserInfo({ nickname: profileForm.nickname })
      ElMessage.success('保存成功')
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    profileLoading.value = false
  }
}

// 修改密码
const passwordRef = ref(null)
const passwordLoading = ref(false)
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (_, value, cb) => {
        if (value !== passwordForm.newPassword) { cb(new Error('两次密码不一致')) } else { cb() }
      },
      trigger: 'blur'
    }
  ]
}

async function changePassword() {
  const valid = await passwordRef.value?.validate().catch(() => false)
  if (!valid) return
  passwordLoading.value = true
  try {
    const res = await customerApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (res.code === 200) {
      ElMessage.success('密码修改成功，请重新登录')
      userStore.logout()
      setTimeout(() => { window.location.href = '/#/login' }, 500)
    } else {
      ElMessage.error(res.message || '修改失败')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '修改失败')
  } finally {
    passwordLoading.value = false
  }
}
</script>

<style scoped>
.profile-page {
  max-width: 600px;
  margin: 0 auto;
  padding: 24px;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
}

.page-header h2 {
  font-size: 20px;
  font-weight: 600;
  color: #262626;
  margin: 0;
}

.back-btn {
  font-size: 14px;
  color: #595959;
}

.info-card {
  background: #FFFFFF;
  border-radius: 8px;
  padding: 24px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #262626;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid #F0F0F0;
}
</style>