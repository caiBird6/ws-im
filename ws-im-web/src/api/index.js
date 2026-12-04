import request from './request'
import * as mock from './mock'

export const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'

/* ---------------- 认证 ---------------- */
export function register(payload) {
  if (USE_MOCK) return mock.register(payload)
  return request.post('/auth/register', payload)
}

export function login(payload) {
  if (USE_MOCK) return mock.login(payload)
  return request.post('/auth/login', payload)
}

export function logout() {
  if (USE_MOCK) return Promise.resolve({ code: 0, data: null })
  return request.post('/auth/logout')
}

export function getMe() {
  if (USE_MOCK) return mock.me()
  return request.get('/users/me')
}

/** 改自己的资料（昵称 / 签名 / 地区） */
export function updateMe(payload) {
  if (USE_MOCK) return mock.updateMe(payload)
  return request.put('/users/me', payload)
}

/** 修改密码（旧密码 + 新密码）。成功后旧 token 就作废了 */
export function updatePassword(payload) {
  if (USE_MOCK) return Promise.resolve({ code: 0, data: null })
  return request.put('/users/me/password', payload)
}

/* ---------------- 好友 ---------------- */
export function searchUsers(keyword) {
  if (USE_MOCK) return mock.searchUsers(keyword)
  return request.get('/users', { params: { keyword } })
}

/** 用户详情（看资料卡用） */
export function getUserProfile(userId) {
  if (USE_MOCK) return mock.getUserProfile(userId)
  return request.get(`/users/${userId}`)
}

export function listFriends() {
  if (USE_MOCK) return mock.listFriends()
  return request.get('/friends')
}

export function listRequests() {
  if (USE_MOCK) return mock.listRequests()
  return request.get('/friends/requests', { params: { status: 'PENDING' } })
}

export function sendFriendRequest(payload) {
  if (USE_MOCK) return mock.sendFriendRequest(payload)
  return request.post('/friends/requests', payload)
}

export function handleRequest(id, action) {
  if (USE_MOCK) return mock.handleRequest(id, action)
  return request.put(`/friends/requests/${id}`, { action })
}

export function deleteFriend(friendId) {
  if (USE_MOCK) return mock.deleteFriend(friendId)
  return request.delete(`/friends/${friendId}`)
}

/* ---------------- 会话 ---------------- */
export function listConversations() {
  if (USE_MOCK) return mock.listConversations()
  return request.get('/conversations')
}

export function createConversation(peerUserId) {
  if (USE_MOCK) return mock.createConversation({ peerUserId })
  return request.post('/conversations', { peerUserId })
}

export function unreadTotal() {
  if (USE_MOCK) return mock.unreadTotal()
  return request.get('/conversations/unread')
}

/* ---------------- 消息 ---------------- */
export function listMessages(convId, params) {
  if (USE_MOCK) return mock.listMessages(convId, params)
  return request.get(`/conversations/${convId}/messages`, { params })
}

export function sendMessage(convId, payload) {
  if (USE_MOCK) return mock.sendMessage(convId, payload)
  return request.post(`/conversations/${convId}/messages`, payload)
}

export function markRead(convId) {
  if (USE_MOCK) return mock.markRead(convId)
  return request.post(`/conversations/${convId}/read`)
}

export function recallMessage(msgId) {
  if (USE_MOCK) return mock.recallMessage(msgId)
  return request.post(`/messages/${msgId}/recall`)
}

/* ---------------- 上传 ---------------- */
/** 头像上传。file 传 Blob/File；userId 目前靠前端带，等 JWT 拦截器做好就能删掉这个参数 */
export function uploadAvatar(file, userId) {
  const fd = new FormData()
  fd.append('file', file, 'avatar.jpg')
  fd.append('userId', userId)
  // Content-Type 千万别手动写，axios 会自动补上带 boundary 的那个
  return request.post('/files/avatar', fd)
}

/** 通用上传：图片、语音都走这里，返回 OSS 上的 URL */
export function uploadFile(file, filename) {
  const fd = new FormData()
  fd.append('file', file, filename || file.name)
  return request.post('/files', fd)
}

/* ---------------- 我的表情 ---------------- */
export function listStickers() {
  return request.get('/stickers')
}

export function addSticker(url) {
  return request.post('/stickers', { url })
}

export function removeSticker(id) {
  return request.delete(`/stickers/${id}`)
}

export { mock }
