import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
const Dashboard = () => import('../views/Dashboard.vue')
const OrderList = () => import('../views/OrderList.vue')
const CourierList = () => import('../views/CourierList.vue')
const Dispatch = () => import('../views/Dispatch.vue')
const Track = () => import('../views/Track.vue')
const SignRecord = () => import('../views/SignRecord.vue')
const ExceptionOrder = () => import('../views/ExceptionOrder.vue')
const FeedbackManager = () => import('../views/FeedbackManager.vue')
const Login = () => import('../views/Login.vue')
const Register = () => import('../views/Register.vue')
const CourierDashboard = () => import('../views/CourierDashboard.vue')
const CourierTasks = () => import('../views/CourierTasks.vue')
const CourierProfile = () => import('../views/CourierProfile.vue')
const UserHome = () => import('../views/user/Home.vue')
const OrderCreate = () => import('../views/user/OrderCreate.vue')
const OrderTrack = () => import('../views/user/OrderTrack.vue')
const OrderDetail = () => import('../views/user/OrderDetail.vue')
const UserProfile = () => import('../views/user/UserProfile.vue')


const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: Login, meta: { requiresAuth: false } },
    { path: '/register', name: 'register', component: Register, meta: { requiresAuth: false } },

    // ===== 管理员路由 =====
    { path: '/', name: 'dashboard', component: Dashboard, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/orders', name: 'orders', component: OrderList, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/couriers', name: 'couriers', component: CourierList, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/dispatch', name: 'dispatch', component: Dispatch, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/track', name: 'track', component: Track, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/sign', name: 'sign', component: SignRecord, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/exception', name: 'exception', component: ExceptionOrder, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },
    { path: '/feedback-admin', name: 'feedback-admin', component: FeedbackManager, meta: { requiresAuth: true, role: ['ADMIN', 'MANAGER'] } },

    // ===== 配送员路由 =====
    { path: '/courier/home', name: 'courier-home', component: CourierDashboard, meta: { requiresAuth: true, role: 'COURIER' } },
    { path: '/courier/tasks', name: 'courier-tasks', component: CourierTasks, meta: { requiresAuth: true, role: 'COURIER' } },
    { path: '/courier/profile', name: 'courier-profile', component: CourierProfile, meta: { requiresAuth: true, role: 'COURIER' } },

    { path: '/user/login', redirect: '/login' },
    // ===== 用户端路由（CUSTOMER）=====
    { path: '/user', name: 'user-home', component: UserHome, meta: { requiresAuth: true, role: 'CUSTOMER' } },
    { path: '/user/create', name: 'user-create', component: OrderCreate, meta: { requiresAuth: true, role: 'CUSTOMER' } },
    { path: '/user/track', name: 'user-track', component: OrderTrack, meta: { requiresAuth: true, role: 'CUSTOMER' } },
    { path: '/user/list/:phone', name: 'user-list', component: OrderTrack, meta: { requiresAuth: true, role: 'CUSTOMER' } },
    { path: '/user/order/:orderNo', name: 'user-detail', component: OrderDetail, meta: { requiresAuth: true, role: 'CUSTOMER' } },
    { path: '/user/profile', name: 'user-profile', component: UserProfile, meta: { requiresAuth: true, role: 'CUSTOMER' } },
  ]
})

// 全局路由守卫
router.beforeEach((to, from, next) => {
  let token = ''
  let role = null

  // 优先从 Pinia Store 获取（正常流程）
  try {
    const userStore = useUserStore()
    token = userStore.token
    role = userStore.role
  } catch (e) {
    // Store 未初始化（main.js 加载顺序问题），fallback 到 localStorage
    token = localStorage.getItem('logistics_token') || ''
    try {
      const raw = localStorage.getItem('logistics_user_info')
      role = raw ? JSON.parse(raw).role : null
    } catch {
      // localStorage 数据损坏，清除后重新登录
      localStorage.removeItem('logistics_token')
      localStorage.removeItem('logistics_user_info')
      return next('/login')
    }
  }

  // 未登录且不是去登录页 → 跳转登录页
  if (to.meta.requiresAuth !== false && !token) {
    return next('/login')
  }

  // 已登录访问登录/注册页 → 按角色分流
  if ((to.path === '/login' || to.path === '/register') && token) {
    if (!role) {
      // 有 token 但无角色 → 脏数据，清除后留在登录页
      try { useUserStore().logout() } catch { localStorage.clear() }
      return next()
    }
    return next(role === 'COURIER' ? '/courier/home' : (role === 'CUSTOMER' ? '/user' : '/'))
  }

  // 角色路由守卫：访问了不属于自己角色的页面，显示提示后跳转
  if (to.meta.role) {
    const allowedRoles = Array.isArray(to.meta.role) ? to.meta.role : [to.meta.role]
    if (!allowedRoles.includes(role)) {
      if (role) {
        console.warn(`[路由守卫] 角色 ${role} 无权访问 ${to.path}，已跳转`)
      }
      if (!role) return next('/login')  // 无角色 → 重新登录
      const target = role === 'COURIER' ? '/courier/home' : (role === 'CUSTOMER' ? '/user' : '/')
      return next(target)
    }
  }

  // 正常放行
  next()
})

export default router
