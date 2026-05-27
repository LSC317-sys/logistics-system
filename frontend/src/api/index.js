import axios from 'axios'
import { useUserStore } from '@/store/user'

const api = axios.create({
  baseURL: '/api'
})

// 请求拦截器：带上 token
api.interceptors.request.use(config => {
  const token = localStorage.getItem('logistics_token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

// 全局 loading 状态管理
let pendingRequests = 0
const loadingCallbacks = []

export function onLoadingChange(cb) {
  loadingCallbacks.push(cb)
  return () => {
    const idx = loadingCallbacks.indexOf(cb)
    if (idx >= 0) loadingCallbacks.splice(idx, 1)
  }
}

function setLoading(val) {
  loadingCallbacks.forEach(cb => cb(val))
}

// 在响应拦截器中追踪请求完成
const originalResolve = api.interceptors.response.handlers[0]
if (originalResolve && originalResolve.fulfilled && originalResolve.rejected) {
  const origFulfilled = originalResolve.fulfilled
  originalResolve.fulfilled = (response) => {
    pendingRequests = Math.max(0, pendingRequests - 1)
    if (pendingRequests === 0) setLoading(false)
    return origFulfilled(response)
  }
  const origRejected = originalResolve.rejected
  originalResolve.rejected = (error) => {
    pendingRequests = Math.max(0, pendingRequests - 1)
    if (pendingRequests === 0) setLoading(false)
    return origRejected(error)
  }
}

// 响应拦截器：统一取 data，401 跳转登录
api.interceptors.response.use(
  response => response.data,
  error => {
    if (error.response && error.response.status === 401) {
      // 清除 Pinia 状态和 localStorage
      try {
        const userStore = useUserStore()
        userStore.logout()
      } catch {
        localStorage.removeItem('logistics_token')
        localStorage.removeItem('logistics_user_info')
      }
      window.location.href = '/#/login'
    }
    return Promise.reject(error)
  }
)

// ===== 登录 =====
export const authApi = {
  login: (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data),
}

// ===== CUSTOMER 用户 =====
export const customerApi = {
  login: (data) => api.post('/user/auth/login', data),
  register: (data) => api.post('/user/auth/register', data),
  me: () => api.get('/user/auth/me'),
  updateProfile: (data) => api.put('/user/auth/profile', data),
  changePassword: (data) => api.put('/user/auth/password', data),
}

// ===== 订单 =====
export const orderApi = {
  list: (params) => api.get('/orders', { params }),
  getById: (id) => api.get('/orders/' + id),
  create: (data) => api.post('/orders', data),
  update: (id, data) => api.put('/orders/' + id, data),
  delete: (id) => api.delete('/orders/' + id),
  getPending: () => api.get('/orders/pending'),
  getDispatched: () => api.get('/orders/dispatched'),
  geocode: (orderId, coords) => api.put('/orders/' + orderId + '/geocode', coords),
  geocodeBatch: () => api.post('/orders/geocode-batch'),
  search: (keyword) => api.get('/orders/search', { params: { keyword } }),
  exportExcel: () => api.get('/orders/export', { responseType: 'blob' }),}

// ===== 配送员 =====
export const courierApi = {
  list: () => api.get('/couriers'),
  getById: (id) => api.get('/couriers/' + id),
  create: (data) => api.post('/couriers', data),
  update: (id, data) => api.put('/couriers/' + id, data),
  delete: (id) => api.delete('/couriers/' + id),
  updateStatus: (id, status) => api.put('/couriers/' + id + '/status', { status }),
  updateLocation: (courierId, { latitude, longitude }) =>
    api.post('/couriers/' + courierId + '/location', { latitude, longitude }),
}

// ===== 轨迹 =====
export const trackApi = {
  getByOrder: (orderId) => api.get('/track/order/' + orderId),
  getByCourier: (courierId) => api.get('/track/courier/' + courierId),
  upload: (data) => api.post('/track/upload', data),
}

// ===== 派单 =====
export const dispatchApi = {
  manual: ({ orderId, courierId }) => api.post('/dispatch/assign', { orderId, courierId }),
  auto: () => api.post('/dispatch/auto'),
  batch: (orderIds) => api.post('/dispatch/batch', orderIds),
  preview: (orderId) => api.get('/dispatch/preview', { params: { orderId } }),
}

// ===== 签收 =====
export const signApi = {
  sign: (data) => api.post('/sign', data),
  getByOrderId: (orderId) => api.get('/sign/order/' + orderId),
  list: () => api.get('/sign/list'),
}

// ===== 统计 =====
export const statsApi = {
  overview: () => api.get('/stats/overview'),
  trend: () => api.get('/stats/trend'),
}

// ===== 配送员工作台 =====
export const courierWorkApi = {
  overview: () => api.get('/courier/work/overview'),
  tasks: (status) => api.get('/courier/work/tasks', { params: status ? { status } : {} }),
  updateStatus: (orderId, status) => api.put('/courier/work/tasks/' + orderId + '/status', { status }),
  updateLocation: ({ lat, lng }) => api.put('/courier/work/location', { lat, lng }),
}

// ===== 用户反馈 =====
export const feedbackApi = {
  submit: (data) => api.post('/feedback', data),
  listAll: () => api.get('/feedback'),
  listMy: (submitterId, role) => api.get('/feedback/my', { params: { submitterId, role } }),
  reply: (id, data) => api.put('/feedback/' + id + '/reply', data),
}

// ===== 消息通知 =====
export const notificationApi = {
  list: (userId, role) => api.get('/notification', { params: { userId, role } }),
  countUnread: (userId, role) => api.get('/notification/unread', { params: { userId, role } }),
  markRead: (id) => api.put('/notification/' + id + '/read'),
  markAllRead: (userId, role) => api.put('/notification/read-all', null, { params: { userId, role } }),
}

export default api
