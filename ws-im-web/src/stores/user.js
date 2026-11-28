import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  getMe,
  login as apiLogin,
  logout as apiLogout,
  register as apiRegister,
  updateMe
} from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('im_token') || '')
  const profile = ref(JSON.parse(localStorage.getItem('im_user') || 'null'))

  const isLogin = computed(() => !!token.value)

  function persist(data) {
    token.value = data.token
    profile.value = {
      userId: data.userId,
      account: data.account,
      nickname: data.nickname,
      avatar: data.avatar || null,
      // 登录响应不一定带这两项，先留着，fetchMe 会补全
      region: data.region || null,
      signature: data.signature || null
    }
    localStorage.setItem('im_token', token.value)
    localStorage.setItem('im_user', JSON.stringify(profile.value))
  }

  async function login(payload) {
    const res = await apiLogin(payload)
    if (res.code !== 0) throw new Error(res.message)
    persist(res.data)
    return res.data
  }

  async function register(payload) {
    const res = await apiRegister(payload)
    if (res.code !== 0) throw new Error(res.message)
    return res.data
  }

  async function fetchMe() {
    if (!token.value) return null
    const res = await getMe()
    if (res.code === 0) {
      // 后端没实现头像上传时可能返回 avatar: null，别把本地刚设置的头像冲掉
      const next = { ...profile.value }
      for (const [k, v] of Object.entries(res.data || {})) {
        if (v !== null && v !== undefined) next[k] = v
      }
      profile.value = next
      localStorage.setItem('im_user', JSON.stringify(profile.value))
    }
    return profile.value
  }

  /** 设置头像（base64 dataURL）。真后端有上传接口时，这里改成先上传拿到 URL 再存 */
  function setAvatar(dataUrl) {
    if (!profile.value) profile.value = { avatar: dataUrl }
    else profile.value = { ...profile.value, avatar: dataUrl }
    localStorage.setItem('im_user', JSON.stringify(profile.value))
  }

  /** 清掉头像，退回「昵称首字」 */
  function clearAvatar() {
    if (!profile.value) return
    profile.value = { ...profile.value, avatar: null }
    localStorage.setItem('im_user', JSON.stringify(profile.value))
  }

  /**
   * 保存自己的资料（昵称 / 签名 / 地区）。
   * 失败就抛错，让页面弹提示；成功合并进本地，页面立刻能看到新值。
   */
  async function updateProfile(patch) {
    const res = await updateMe(patch)
    if (res.code !== 0) throw new Error(res.message || '保存失败')
    const next = { ...profile.value }
    for (const [k, v] of Object.entries(res.data || {})) {
      // 后端可能把 avatar 返回成 null，别冲掉本地头像
      if (v !== null && v !== undefined) next[k] = v
    }
    profile.value = next
    localStorage.setItem('im_user', JSON.stringify(profile.value))
    return profile.value
  }

  async function logout() {
    try {
      await apiLogout()
    } catch (e) {
      /* 忽略退出接口失败 */
    }
    token.value = ''
    profile.value = null
    localStorage.removeItem('im_token')
    localStorage.removeItem('im_user')
  }

  return {
    token,
    profile,
    isLogin,
    login,
    register,
    fetchMe,
    logout,
    setAvatar,
    clearAvatar,
    updateProfile
  }
})
