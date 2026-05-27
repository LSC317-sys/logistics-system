<template>
  <div class="feedback-manager">
    <div class="page-header">
      <div>
        <h2 class="page-title">反馈管理</h2>
        <p class="page-desc">查看和处理用户与配送员的反馈意见</p>
      </div>
      <el-button @click="loadData" :loading="loading">刷新</el-button>
    </div>

    <el-table :data="list" stripe v-loading="loading" empty-text="暂无反馈">
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : 'success'" size="small">
            {{ row.status === 0 ? '待处理' : '已处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="type" label="类型" width="100">
        <template #default="{ row }">{{ typeMap[row.type] }}</template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
      <el-table-column prop="submitterName" label="提交人" width="120" />
      <el-table-column label="角色" width="80">
        <template #default="{ row }">{{ row.submitterRole === 'COURIER' ? '配送员' : row.submitterRole === 'CUSTOMER' ? '用户' : '管理员' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="160" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="openDetail(row)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="反馈详情" width="560px" destroy-on-close>
      <div class="detail-content" v-if="detail">
        <div class="detail-meta">
          <el-tag :type="detail.status === 0 ? 'warning' : 'success'" size="small">
            {{ detail.status === 0 ? '待处理' : '已处理' }}
          </el-tag>
          <span class="detail-type">{{ typeMap[detail.type] }}</span>
          <span class="detail-time">{{ detail.createTime }}</span>
        </div>
        <h4 class="detail-title">{{ detail.title }}</h4>
        <p class="detail-body">{{ detail.content }}</p>
        <div class="detail-submitter">
          {{ detail.submitterName }}（{{ detail.submitterRole === 'COURIER' ? '配送员' : detail.submitterRole === 'CUSTOMER' ? '用户' : '管理员' }}）
        </div>

        <div v-if="detail.reply" class="detail-reply">
          <div class="reply-label">管理员回复：</div>
          <div class="reply-text">{{ detail.reply }}</div>
        </div>

        <div v-if="detail.status === 0" class="reply-form">
          <el-input
            v-model="replyText"
            type="textarea"
            :rows="3"
            placeholder="输入回复内容..."
            maxlength="500"
            show-word-limit
          />
          <el-button type="primary" size="small" @click="handleReply" :loading="replying" style="margin-top: 12px;">
            回复并标记已处理
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { feedbackApi } from '../api/index.js'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const loading = ref(false)
const list = ref([])
const detailVisible = ref(false)
const detail = ref(null)
const replyText = ref('')
const replying = ref(false)

const typeMap = {
  SUGGESTION: '功能建议',
  BUG: '问题反馈',
  COMPLAINT: '投诉',
  OTHER: '其他'
}

async function loadData() {
  loading.value = true
  try {
    const res = await feedbackApi.listAll()
    if (res.code === 200) list.value = res.data || []
  } finally {
    loading.value = false
  }
}

function openDetail(row) {
  detail.value = row
  replyText.value = ''
  detailVisible.value = true
}

async function handleReply() {
  if (!replyText.value.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  replying.value = true
  try {
    const adminName = userStore.userInfo?.realName || userStore.userInfo?.username || '管理员'
    await feedbackApi.reply(detail.value.id, { reply: replyText.value, adminName })
    ElMessage.success('已回复')
    detail.value.status = 1
    detail.value.reply = replyText.value
    loadData()
  } catch {
    ElMessage.error('回复失败')
  } finally {
    replying.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.feedback-manager { max-width: 100%; }

.page-header {
  display: flex; align-items: center; justify-content: space-between; margin-bottom: 24px;
}
.page-title { font-size: 20px; font-weight: 600; color: #262626; margin: 0; }
.page-desc { font-size: 14px; color: #8C8C8C; margin: 4px 0 0; }

.detail-content { padding: 0; }
.detail-meta { display: flex; align-items: center; gap: 12px; margin-bottom: 16px; }
.detail-type { font-size: 13px; color: #8C8C8C; }
.detail-time { font-size: 13px; color: #BFBFBF; }
.detail-title { font-size: 18px; font-weight: 600; color: #262626; margin: 0 0 12px; }
.detail-body { font-size: 14px; color: #595959; line-height: 1.8; white-space: pre-wrap; margin: 0 0 16px; }
.detail-submitter { font-size: 13px; color: #8C8C8C; padding-bottom: 16px; border-bottom: 1px solid #F0F0F0; }
.detail-reply { margin-top: 16px; padding: 12px; background: #F6FFED; border-radius: 6px; }
.reply-label { font-size: 13px; color: #52C41A; font-weight: 500; margin-bottom: 6px; }
.reply-text { font-size: 14px; color: #262626; line-height: 1.6; }
.reply-form { margin-top: 16px; }
</style>