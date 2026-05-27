<template>
  <div id="app" class="app-wrapper" :class="{'is-login': isLoginPage}">
    <!-- 登录/注册页（无布局） -->
    <template v-if="isLoginPage">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </template>

    <!-- 主应用布局 -->
    <template v-else>
      <!-- 侧边栏 -->
      <aside class="sidebar" :class="{'sidebar-collapsed': sidebarCollapsed}">
        <div class="sidebar-logo">
          <svg viewBox="0 0 40 40" class="logo-icon" width="32" height="32">
            <rect x="3" y="10" width="26" height="16" rx="2" fill="none" stroke="#1890FF" stroke-width="2"/>
            <circle cx="9" cy="28" r="4" fill="none" stroke="#1890FF" stroke-width="2"/>
            <circle cx="23" cy="28" r="4" fill="none" stroke="#1890FF" stroke-width="2"/>
            <path d="M9 26 Q9 18 16 16 Q23 14 23 26" fill="none" stroke="#1890FF" stroke-width="1.5"/>
          </svg>
          <transition name="fade">
            <span v-if="!sidebarCollapsed" class="logo-text">ExpressLog</span>
          </transition>
        </div>

        <!-- 管理员菜单 -->
        <el-menu
          v-if="userRole === 'ADMIN'"
          :default-active="activeMenu"
          background-color="#001529"
          text-color="rgba(255,255,255,0.65)"
          active-text-color="#FFFFFF"
          :collapse="sidebarCollapsed"
          router
        >
          <el-menu-item index="/">
            <el-icon><DataBoard /></el-icon>
            <span>数据大屏</span>
          </el-menu-item>
          <el-menu-item index="/orders">
            <el-icon><Box /></el-icon>
            <span>订单管理</span>
          </el-menu-item>
          <el-menu-item index="/couriers">
            <el-icon><UserFilled /></el-icon>
            <span>配送员管理</span>
          </el-menu-item>
          <el-menu-item index="/dispatch">
            <el-icon><Management /></el-icon>
            <span>智能派单</span>
          </el-menu-item>
          <el-menu-item index="/track">
            <el-icon><Location /></el-icon>
            <span>实时轨迹</span>
          </el-menu-item>
          <el-menu-item index="/sign">
            <el-icon><Edit /></el-icon>
            <span>签收确认</span>
          </el-menu-item>
          <el-menu-item index="/exception">
            <el-icon><Warning /></el-icon>
            <span>异常订单</span>
          </el-menu-item>
          <el-menu-item index="/feedback-admin">
            <el-icon><ChatLineSquare /></el-icon>
            <span>反馈管理</span>
          </el-menu-item>
        </el-menu>

        <!-- 配送员菜单 -->
        <el-menu
          v-else-if="userRole === 'COURIER'"
          :default-active="activeMenu"
          background-color="#001529"
          text-color="rgba(255,255,255,0.65)"
          active-text-color="#FFFFFF"
          :collapse="sidebarCollapsed"
          router
        >
          <el-menu-item index="/courier/home">
            <el-icon><HomeFilled /></el-icon>
            <span>工作台</span>
          </el-menu-item>
          <el-menu-item index="/courier/tasks">
            <el-icon><List /></el-icon>
            <span>我的任务</span>
          </el-menu-item>
          <el-menu-item index="/courier/profile">
            <el-icon><User /></el-icon>
            <span>个人中心</span>
          </el-menu-item>
        </el-menu>
      </aside>

      <!-- 主区域 -->
      <div class="main-container" :class="{'main-expanded': sidebarCollapsed}">
        <!-- 头部 -->
        <header class="app-header">
          <div class="header-left">
            <div class="collapse-btn" @click="sidebarCollapsed = !sidebarCollapsed">
              <el-icon><Fold /></el-icon>
            </div>
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
              <el-breadcrumb-item v-if="currentPageTitle">{{ currentPageTitle }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
          <div class="header-right">
            <!-- 通知中心 -->
            <el-popover
              placement="bottom-end"
              :width="360"
              trigger="click"
              @show="loadNotifications"
            >
              <template #reference>
                <div class="header-icon-btn">
                  <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0">
                    <el-icon :size="18"><Bell /></el-icon>
                  </el-badge>
                </div>
              </template>
              <div class="notif-panel">
                <div class="notif-header">
                  <span class="notif-title">消息通知</span>
                  <el-button text type="primary" size="small" @click="markAllRead" :disabled="unreadCount === 0">
                    全部已读
                  </el-button>
                </div>
                <div class="notif-list" v-if="notifications.length > 0">
                  <div
                    v-for="item in notifications"
                    :key="item.id"
                    class="notif-item"
                    :class="{ unread: item.isRead === 0 }"
                    @click="handleNotifClick(item)"
                  >
                    <div class="notif-dot" v-if="item.isRead === 0"></div>
                    <div class="notif-body">
                      <div class="notif-item-title">{{ item.title }}</div>
                      <div class="notif-item-content">{{ item.content }}</div>
                      <div class="notif-item-time">{{ item.createTime }}</div>
                    </div>
                  </div>
                </div>
                <div class="notif-empty" v-else>暂无通知</div>
              </div>
            </el-popover>

            <!-- 设置 -->
            <el-dropdown trigger="click" @command="handleSetting">
              <div class="header-icon-btn">
                <el-icon :size="18"><Setting /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人资料</el-dropdown-item>
                  <el-dropdown-item command="feedback">
                    <el-icon style="margin-right: 6px;"><ChatLineSquare /></el-icon>意见反馈
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout">
                    <span style="color: #FF4D4F;">退出登录</span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-dropdown trigger="click">
              <div class="user-dropdown">
                <el-avatar :size="32" :icon="UserFilled" style="background-color: #1890FF;" />
                <span class="user-name">{{ user?.username || user?.realName || '用户' }}</span>
                <el-icon class="dropdown-arrow"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item disabled>
                    <span style="color: #8C8C8C;">{{ roleLabel }}</span>
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="logout">
                    <span style="color: #FF4D4F;">退出登录</span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </header>

        <!-- 内容区 -->
        <main class="app-main">
          <router-view v-slot="{ Component }">
            <transition name="page-slide" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </main>
      </div>
    </template>

    <!-- 反馈对话框 -->
    <el-dialog v-model="showFeedbackDialog" title="意见反馈" width="500px" destroy-on-close>
      <FeedbackForm
        v-if="user"
        :submitterId="user.id || user.userId || 1"
        :submitterRole="userRole"
        :submitterName="user.realName || user.username || ''"
        @submitted="showFeedbackDialog = false"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from './store/user'
import {
  DataBoard, Box, UserFilled, Management, Location,
  Edit, Warning, HomeFilled, List, User, Fold,
  Bell, Setting, ArrowDown, ChatLineSquare
} from '@element-plus/icons-vue'
import { notificationApi } from './api/index.js'
import FeedbackForm from './components/FeedbackForm.vue'

const route = useRoute()
const router = useRouter()

const sidebarCollapsed = ref(false)

const isLoginPage = computed(() =>
  route.path === '/login' || route.path === '/register'
)

const userStore = useUserStore()
const user = computed(() => userStore.userInfo)
const userRole = computed(() => userStore.role || '')

// 通知
const notifications = ref([])
const unreadCount = ref(0)
let notifTimer = null

const roleLabel = computed(() =>
  userRole.value === 'COURIER' ? '配送员' : userRole.value === 'CUSTOMER' ? '用户' : '管理员'
)

const activeMenu = computed(() => {
  const path = route.path
  if (path === '/') return '/'
  if (path.startsWith('/orders')) return '/orders'
  if (path.startsWith('/couriers')) return '/couriers'
  if (path.startsWith('/dispatch')) return '/dispatch'
  if (path.startsWith('/track')) return '/track'
  if (path.startsWith('/sign')) return '/sign'
  if (path.startsWith('/exception')) return '/exception'
  if (path.startsWith('/feedback-admin')) return '/feedback-admin'
  if (path.startsWith('/courier/home')) return '/courier/home'
  if (path.startsWith('/courier/tasks')) return '/courier/tasks'
  if (path.startsWith('/courier/profile')) return '/courier/profile'
  return ''
})

const pageTitleMap = {
  '/': '数据大屏',
  '/orders': '订单管理',
  '/couriers': '配送员管理',
  '/dispatch': '智能派单',
  '/track': '实时轨迹',
  '/sign': '签收确认',
  '/exception': '异常订单',
  '/feedback-admin': '反馈管理',
  '/courier/home': '工作台',
  '/courier/tasks': '我的任务',
  '/courier/profile': '个人中心'
}

const currentPageTitle = computed(() => {
  for (const [key, title] of Object.entries(pageTitleMap)) {
    if (route.path.startsWith(key) && key !== '/') return title
  }
  return pageTitleMap[route.path] || ''
})

const logout = () => {
  userStore.logout()
  router.push('/login')
}

// 通知
async function loadNotifications() {
  if (!user.value || !userRole.value) return
  try {
    const role = userRole.value === 'CUSTOMER' ? 'CUSTOMER' : 'COURIER'
    const userId = user.value.id || user.value.userId || 1
    // 仅 ADMIN/COURIER 有通知系统，CUSTOMER 暂时跳过
    if (userRole.value === 'CUSTOMER') return
    const [listRes, countRes] = await Promise.all([
      notificationApi.list(userId, userRole.value),
      notificationApi.countUnread(userId, userRole.value)
    ])
    if (listRes.code === 200) notifications.value = listRes.data || []
    if (countRes.code === 200) unreadCount.value = countRes.data || 0
  } catch {}
}

async function fetchUnreadCount() {
  if (!user.value || !userRole.value || userRole.value === 'CUSTOMER') return
  try {
    const userId = user.value.id || user.value.userId || 1
    const res = await notificationApi.countUnread(userId, userRole.value)
    if (res.code === 200) unreadCount.value = res.data || 0
  } catch {}
}

async function markAllRead() {
  if (!user.value || !userRole.value) return
  try {
    const userId = user.value.id || user.value.userId || 1
    await notificationApi.markAllRead(userId, userRole.value)
    unreadCount.value = 0
    notifications.value = notifications.value.map(n => ({ ...n, isRead: 1 }))
  } catch {}
}

async function handleNotifClick(item) {
  if (item.isRead === 0) {
    try {
      await notificationApi.markRead(item.id)
      item.isRead = 1
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch {}
  }
  // 跳转到反馈管理
  if (item.refId && userRole.value === 'ADMIN') {
    router.push('/feedback-admin')
  }
}

const showFeedbackDialog = ref(false)

function handleSetting(command) {
  if (command === 'feedback') {
    // 弹出反馈对话框
    showFeedbackDialog.value = true
  } else if (command === 'profile') {
    if (userRole.value === 'COURIER') {
      router.push('/courier/profile')
    }
  } else if (command === 'logout') {
    logout()
  }
}

onMounted(() => {
  fetchUnreadCount()
  notifTimer = setInterval(fetchUnreadCount, 60000)
})

onUnmounted(() => {
  if (notifTimer) clearInterval(notifTimer)
})
</script>

<style>
@import './styles/global.css';
</style>

<style scoped>
/* 应用根容器 */
.app-wrapper {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background-color: var(--content-bg);
}

.app-wrapper.is-login {
  display: block;
}

/* ===== 侧边栏 ===== */
.sidebar {
  width: 220px;
  min-width: 220px;
  background: var(--sidebar-bg);
  display: flex;
  flex-direction: column;
  transition: width 0.3s ease, min-width 0.3s ease;
  overflow: hidden;
  z-index: 10;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.15);
}

.sidebar-collapsed {
  width: 64px;
  min-width: 64px;
}

/* Logo区域 */
.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  height: 64px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  overflow: hidden;
}

.sidebar-collapsed .sidebar-logo {
  justify-content: center;
  padding: 0;
}

.logo-icon {
  flex-shrink: 0;
}

.logo-text {
  font-size: 18px;
  font-weight: 700;
  color: #FFFFFF;
  letter-spacing: 1px;
  white-space: nowrap;
}

/* 菜单覆盖 */
.sidebar :deep(.el-menu) {
  border-right: none;
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}

.sidebar :deep(.el-menu--collapse) {
  width: 64px;
}

.sidebar :deep(.el-menu-item) {
  height: 48px;
  line-height: 48px;
  margin: 2px 8px;
  border-radius: 6px;
}

.sidebar :deep(.el-menu-item:hover) {
  background-color: rgba(255, 255, 255, 0.08) !important;
}

.sidebar :deep(.el-menu-item.is-active) {
  background-color: rgba(24, 144, 255, 0.2) !important;
  color: #FFFFFF !important;
  border-right: none;
}

.sidebar :deep(.el-menu-item .el-icon) {
  font-size: 18px;
}

/* ===== 主区域 ===== */
.main-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: margin-left 0.3s ease;
}

/* ===== 头部 ===== */
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  background: #FFFFFF;
  border-bottom: 1px solid #F0F0F0;
  padding: 0 24px;
  flex-shrink: 0;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 4px;
  cursor: pointer;
  color: #595959;
  transition: all 0.2s ease;
}

.collapse-btn:hover {
  background-color: #F0F0F0;
  color: #1890FF;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 4px;
  cursor: pointer;
  color: #595959;
  transition: all 0.2s ease;
}

.header-icon-btn:hover {
  background-color: #F0F0F0;
  color: #1890FF;
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.2s ease;
}

.user-dropdown:hover {
  background-color: #F0F0F0;
}

.user-name {
  font-size: 14px;
  color: #262626;
}

.dropdown-arrow {
  color: #BFBFBF;
  font-size: 12px;
}

/* ===== 主内容区 ===== */
.app-main {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 24px;
  background-color: var(--content-bg);
}

/* 页面切换动画 */
.page-slide-enter-active,
.page-slide-leave-active {
  transition: all 0.3s ease;
}

.page-slide-enter-from {
  opacity: 0;
  transform: translateY(12px);
}

.page-slide-leave-to {
  opacity: 0;
  transform: translateY(-12px);
}

/* 淡入动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* 面包屑样式 */
:deep(.el-breadcrumb) {
  font-size: 14px;
}

:deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: #262626;
  font-weight: 500;
}

/* 通知面板 */
.notif-panel {
  max-height: 400px;
  display: flex;
  flex-direction: column;
}

.notif-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid #F0F0F0;
}

.notif-title {
  font-size: 15px;
  font-weight: 600;
  color: #262626;
}

.notif-list {
  flex: 1;
  overflow-y: auto;
  max-height: 340px;
}

.notif-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 8px;
  cursor: pointer;
  border-radius: 6px;
  transition: background 0.15s;
  border-bottom: 1px solid #FAFAFA;
}

.notif-item:hover {
  background: #F5F5F5;
}

.notif-item.unread {
  background: #F0F7FF;
}

.notif-item.unread:hover {
  background: #E6F4FF;
}

.notif-dot {
  width: 8px;
  height: 8px;
  background: #1890FF;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 5px;
}

.notif-body {
  flex: 1;
  min-width: 0;
}

.notif-item-title {
  font-size: 14px;
  font-weight: 500;
  color: #262626;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notif-item-content {
  font-size: 12px;
  color: #8C8C8C;
  line-height: 1.5;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notif-item-time {
  font-size: 12px;
  color: #BFBFBF;
}

.notif-empty {
  text-align: center;
  color: #BFBFBF;
  font-size: 14px;
  padding: 40px 0;
}
</style>