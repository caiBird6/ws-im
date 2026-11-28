import { ElMessage, ElMessageBox } from 'element-plus'

/**
 * Element Plus 的提示默认挂在 body 上，样式由 main.css 统一成暗色玻璃，
 * 位置也压在 Dock 上方（bottom: 96px），不遮标题。
 */
function show(type, msg, extra) {
  ElMessage({ ...extra, type, message: msg })
}

export const toast = {
  success: (msg, extra) => show('success', msg, extra),
  error: (msg, extra) => show('error', msg, extra),
  warning: (msg, extra) => show('warning', msg, extra),
  info: (msg, extra) => show('info', msg, extra)
}

/** 确认框：统一的暗色玻璃样式在 main.css 里 */
export function confirm(message, title, options = {}) {
  return ElMessageBox.confirm(message, title, options)
}
