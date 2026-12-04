/**
 * 原生 WebSocket 客户端。
 * 后端用的是 TextWebSocketHandler，不是 STOMP，所以这里不用 @stomp/stompjs。
 * 连接时把 token 挂在 query 上：/api/v1/ws?token=xxx
 */

// 优先读环境变量；没配就自动用「当前页面协议 + 域名」，上线同域部署时不用改
const WS_BASE =
  import.meta.env.VITE_WS_URL ||
  `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/api/v1/ws`
const HEARTBEAT_MS = 30000
const MAX_RETRY_MS = 30000

let ws = null
let heartbeatTimer = null
let retryTimer = null
let retryDelay = 1000
let currentToken = ''
let onMessage = null
let onStatus = null

function buildUrl(token) {
  return `${WS_BASE}?token=${encodeURIComponent(token)}`
}

export function connect(token, handlers = {}) {
  if (!token) return

  currentToken = token
  onMessage = handlers.onMessage || null
  onStatus = handlers.onStatus || null

  if (ws && (ws.readyState === WebSocket.OPEN || ws.readyState === WebSocket.CONNECTING)) {
    return
  }

  ws = new WebSocket(buildUrl(token))

  ws.onopen = () => {
    retryDelay = 1000
    startHeartbeat()
    onStatus?.('open')
    console.log('[ws] 已连接')
  }

  ws.onmessage = (event) => {
    if (event.data === 'pong') return
    try {
      const data = JSON.parse(event.data)
      onMessage?.(data)
    } catch (e) {
      console.warn('[ws] 消息解析失败', e)
    }
  }

  ws.onclose = (e) => {
    console.warn('[ws] 连接关闭, code=', e.code, 'reason=', e.reason)
    stopHeartbeat()
    ws = null
    onStatus?.('closed')
    scheduleReconnect()
  }

  ws.onerror = (e) => {
    console.error('[ws] 连接错误', e)
    ws?.close()
  }
}

function scheduleReconnect() {
  if (!currentToken) return
  clearTimeout(retryTimer)
  retryTimer = setTimeout(() => {
    connect(currentToken, { onMessage, onStatus })
    // 指数退避：1s → 1.6s → 2.5s → 4s … 最多 30s
    retryDelay = Math.min(retryDelay * 1.6, MAX_RETRY_MS)
  }, retryDelay)
}

function startHeartbeat() {
  stopHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (ws && ws.readyState === WebSocket.OPEN) {
      ws.send('ping')
    }
  }, HEARTBEAT_MS)
}

function stopHeartbeat() {
  clearInterval(heartbeatTimer)
  heartbeatTimer = null
}

export function disconnect() {
  currentToken = ''
  clearTimeout(retryTimer)
  stopHeartbeat()
  ws?.close()
  ws = null
  onStatus?.('idle')
}
