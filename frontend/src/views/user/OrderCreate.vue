<template>
  <div class="order-create">
    <div class="page-header">
      <div>
        <h2 class="page-title">在线寄件</h2>
        <p class="page-desc">填写信息，快速下单</p>
      </div>
    </div>

    <div class="form-card">
      <!-- 发件人信息 -->
      <div class="form-section">
        <div class="section-title">
          <span class="section-dot" style="background: #1890FF;"></span>
          <span>发件人信息</span>
        </div>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="0">
          <div class="form-row">
            <el-form-item prop="senderName" class="half-item">
              <el-input v-model="form.senderName" placeholder="姓名" size="large" />
            </el-form-item>
            <el-form-item prop="senderPhone" class="half-item">
              <el-input v-model="form.senderPhone" placeholder="手机号" size="large" maxlength="11" />
            </el-form-item>
          </div>
          <el-form-item prop="senderAddress">
            <el-input v-model="form.senderAddress" placeholder="发件地址" size="large" />
          </el-form-item>
        </el-form>
      </div>

      <!-- 收件人信息 -->
      <div class="form-section">
        <div class="section-title">
          <span class="section-dot" style="background: #52C41A;"></span>
          <span>收件人信息</span>
        </div>
        <el-form :model="form" :rules="rules" ref="formRef2" label-width="0">
          <div class="form-row">
            <el-form-item prop="receiverName" class="half-item">
              <el-input v-model="form.receiverName" placeholder="姓名" size="large" />
            </el-form-item>
            <el-form-item prop="receiverPhone" class="half-item">
              <el-input v-model="form.receiverPhone" placeholder="手机号" size="large" maxlength="11" />
            </el-form-item>
          </div>
          <el-form-item prop="receiverAddress">
            <el-input v-model="form.receiverAddress" placeholder="收件地址" size="large" />
          </el-form-item>
        </el-form>
      </div>

      <!-- 物品信息 -->
      <div class="form-section">
        <div class="section-title">
          <span class="section-dot" style="background: #FAAD14;"></span>
          <span>物品信息</span>
        </div>
        <el-form :model="form" :rules="rules" ref="formRef3" label-width="0">
          <el-form-item prop="goodsName">
            <el-input v-model="form.goodsName" placeholder="物品名称（如：文件、衣物等）" size="large" />
          </el-form-item>
        </el-form>
      </div>

      <div class="form-footer">
        <el-button @click="$router.push('/user')">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交订单</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../../api/index.js'

const router = useRouter()
const formRef = ref(null)
const formRef2 = ref(null)
const formRef3 = ref(null)
const submitting = ref(false)

const form = reactive({
  senderName: '',
  senderPhone: '',
  senderAddress: '',
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  goodsName: ''
})

const rules = {
  senderName: [{ required: true, message: '请输入发件人姓名', trigger: 'blur' }],
  senderPhone: [
    { required: true, message: '请输入发件人手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  senderAddress: [{ required: true, message: '请输入发件地址', trigger: 'blur' }],
  receiverName: [{ required: true, message: '请输入收件人姓名', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请输入收件人手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  receiverAddress: [{ required: true, message: '请输入收件地址', trigger: 'blur' }],
  goodsName: [{ required: true, message: '请输入物品名称', trigger: 'blur' }]
}

async function handleSubmit() {
  const valid1 = await formRef.value?.validate().catch(() => false)
  const valid2 = await formRef2.value?.validate().catch(() => false)
  const valid3 = await formRef3.value?.validate().catch(() => false)
  if (!valid1 || !valid2 || !valid3) return

  submitting.value = true
  try {
    const res = await api.post('/orders', form)
    if (res.code === 200) {
      ElMessage.success('下单成功')
      router.push('/user/track?phone=' + form.senderPhone)
    } else {
      ElMessage.error(res.message || '下单失败')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '下单失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.order-create {
  max-width: 100%;
  background: #F0F2F5;
  min-height: 100vh;
  padding: 24px;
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

.form-card {
  background: #FFFFFF;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 24px;
  max-width: 600px;
  margin: 0 auto;
}

.form-section {
  margin-bottom: 32px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #262626;
  margin-bottom: 16px;
}

.section-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.form-row {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}

.half-item {
  flex: 1;
  margin-bottom: 0;
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 24px;
  border-top: 1px solid #F0F0F0;
}
</style>