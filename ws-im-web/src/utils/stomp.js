import { Client } from '@stomp/stompjs'

let client = null

/**
 * 建立 STOMP 连接
 * @param {Object} opts
 * @param {string} opts.token JWT
 * @param {(payload:Object)=>void} opts.onChat   /user/queue/chat
 * @param {(payload:Object)=>void} opts.onNotice /user/queue/notice
 * @param {(status:string)=>void} opts.onStatus  connecting|connected|closed|error
 */
export function connectStomp({ token, onChat, onNotice, onStatus }) {
  if (client && client.active) return client

  const base = import.meta.env.VITE_WS_URL || 'ws://localhost:8081/ws/chat'

  client = new Client({
    brokerURL: `${base}?token=${encodeURIComponent(token)}`,
    reconnectDelay: 3000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    debug: () => {},

    onConnect: () => {
      onStatus?.('connected')
      client.subscribe('/user/queue/chat', (frame) => {
        try {
          onChat?.(JSON.parse(frame.body))
        } catch (e) {
          console.error('[ws] chat 解析失败', frame.body)
        }
      })
      client.subscribe('/user/queue/notice', (frame) => {
        try {
          onNotice?.(JSON.parse(frame.body))
        } catch (e) {
          console.error('[ws] notice 解析失败', frame.body)
        }
      })
    },

    onWebSocketClose: () => onStatus?.('closed'),
    onStompError: (frame) => {
      console.error('[ws] STOMP 错误', frame.headers?.message)
      onStatus?.('error')
    },
    onWebSocketError: () => onStatus?.('error')
  })

  onStatus?.('connecting')
  client.activate()
  return client
}

export function disconnectStomp() {
  if (!client) return
  try {
    client.deactivate()
  } catch (e) {
    /* ignore */
  }
  client = null
}

export function isConnected() {
  return !!client && client.connected
}
