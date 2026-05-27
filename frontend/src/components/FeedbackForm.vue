<template>
  <div class="feedback-form">
    <div class="form-header">
      <h3>意见反馈</h3>
      <p>您的反馈将帮助我们改进服务</p>
    </div>
    <el-form :model="form" :rules="rules" ref="formRef" label-width="0" size="large">
      <el-form-item prop="title">
        <el-input v-model="form.title" placeholder="请简要描述问题或建议" maxlength="200" show-word-limit />
      </el-form-item>
      <el-form-item prop="type">
        <el-radio-group v-model="form.type">
          <el-radio-button value="SUGGESTION">功能建议</el-radio-button>
          <el-radio-button value="BUG">问题反馈</el-radio-button>
          <el-radio-button value="COMPLAINT">投诉</el-radio-button>
          <el-radio-button value="OTHER">其他</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="5"
          placeholder="请详细描述..."
          maxlength="1000"
          show-word-limit
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSubmit" :loading="submitting" style="width: 100%;">
          提交反馈
        </el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { feedbackApi } from '../api/index.js'

const props = defineProps({
  submitterId: { type: Number, required: true },
  submitterRole: { type: String, required: true },
  submitterName: { type: String, default: '' }
})

const emit = defineEmits(['submitted'])

const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  title: '',
  type: 'SUGGESTION',
  content: ''
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    await feedbackApi.submit({
      title: form.title,
      type: form.type,
      content: form.content,
      submitterId: props.submitterId,
      submitterRole: props.submitterRole,
      submitterName: props.submitterName
    })
    ElMessage.success('反馈已提交，感谢您的意见！')
    form.title = ''
    form.content = ''
    form.type = 'SUGGESTION'
    emit('submitted')
  } catch {
    ElMessage.error('提交失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.feedback-form {
  padding: 0;
}

.form-header {
  margin-bottom: 20px;
  text-align: center;
}

.form-header h3 {
  font-size: 18px;
  font-weight: 600;
  color: #262626;
  margin: 0;
}

.form-header p {
  font-size: 13px;
  color: #8C8C8C;
  margin: 6px 0 0;
}
</style>