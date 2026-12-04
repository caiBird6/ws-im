import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || 'http://localhost:8081/api/v1',
  timeout: 10000
})

/** 拦截器不在组件里，拿不到 toast 工具，直接调 ElMessage */
function tip(type, text) {
  ElMessage({ type, message: text })
}

request.interceptors.request.use((cfg) => {
  const token = localStorage.getItem('im_token')
  if (token) cfg.headers.Authorization = `Bearer ${token}`
  return cfg
})

request.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && body.code !== 0) {
      tip('error', body.message || '请求失败')
      // 打个标记：这里已经弹过提示了，页面 catch 里别再弹第二次
      return Promise.reject(Object.assign(new Error(body.message || '请求失败'), { _handled: true }))
    }
    return body
  },
  (err) => {
    const status = err.response?.status
    const msg = err.response?.data?.message
    if (status === 401) {
      localStorage.removeItem('im_token')
      localStorage.removeItem('im_user')
      if (location.pathname !== '/login') location.href = '/login'
      tip('error', '登录已失效，请重新登录')
    } else if (status === 404) {
      // 后端还没写的接口：控制台留个记号，不弹红字刷屏，联调时才看得清哪些是真错
      const method = (err.config?.method || 'get').toUpperCase()
      console.warn(`[接口未实现] ${method} ${err.config?.url}`)
    } else if (status === 429) {
      tip('warning', msg || '操作过于频繁，请稍后再试')
    } else {
      tip('error', msg || '网络异常，请检查后端是否启动')
    }
    err._handled = true
    return Promise.reject(err)
  }
)

export default request
