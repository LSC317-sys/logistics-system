import { createApp } from 'vue'
// import './style.css'  // 不使用默认模板样式，用 App.vue 的全局样式
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import router from './router'
import { createPinia } from 'pinia'
import App from './App.vue'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(ElementPlus)
app.use(router)

// 图标按需导入 - 在需要的组件中 import 特定图标并注册

app.mount('#app')

