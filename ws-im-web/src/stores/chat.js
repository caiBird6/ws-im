import { defineStore } from 'pinia'
import { computed, reactive, ref } from 'vue'
import { toast } from '@/utils/ui'
import {
  USE_MOCK,
  createConversation,
  listConversations,
  listFriends,
  listMessages,
  listRequests,
  markRead,
  mock,
  recallMessage,
  sendMessage,
  unreadTotal
} from '@/api'
import { connect as socketConnect, disconnect as socketDisconnect } from '@/utils/socket'
import { useUserStore } from './user'

function genId() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID()
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

export const useChatStore = defineStore('chat', () => {
  const userStore = useUserStore()

  const conversations = ref([])
  const friends = ref([])
  const requests = ref([])
  const activeId = ref(null)
  const messages = reactive({}) // convId -> Message[]
  const hasMore = reactive({}) // convId -> boolean
  const loadingHistory = ref(false)
  const wsStatus = ref('idle')
  const unreadSum = ref(0)

  /** 进入会话时，未读从这里开始：convId -> messageId（在这条之前画「以下为新消息」） */
  const newLineFrom = reactive({})
  /** 每个会话各自的草稿：convId -> string（真实 IM 都会保留） */
  const drafts = reactive({})
  /** mock 回复的定时器，防止重试时重复触发 */
  const mockTimers = {}
  /** markRead 节流时间戳，防止推一条消息就打一次接口 */
  const lastReadAt = {}

  /** 当前登录人的 userId（字段名以接口约定为准，兼容 id） */
  const myId = computed(() => userStore.profile?.userId ?? userStore.profile?.id ?? null)

  const activeConv = computed(
    () => conversations.value.find((c) => String(c.id) === String(activeId.value)) || null
  )
  const activeMessages = computed(() => messages[activeId.value] || [])
  const totalUnread = computed(
    () => unreadSum.value || conversations.value.reduce((s, c) => s + (c.unread || 0), 0)
  )

  /* ---------- 消息列表：追加式，不排序 ---------- */

  /**
   * 本地已有的判断：服务端 id 或 clientMsgId 命中都算同一条。
   * clientMsgId 是关键——自己发的消息，服务端可能也会通过 WS 推回来（多端），
   * 靠它才不会出现两条一模一样的。
   */
  function findIndex(list, msg) {
    return list.findIndex(
      (m) =>
        (msg.id && String(m.id) === String(msg.id)) ||
        (msg.clientMsgId && m.clientMsgId && String(m.clientMsgId) === String(msg.clientMsgId))
    )
  }

  /**
   * 追加消息。为什么不再按 id 排序？
   * 因为刚发的消息只有临时 id（tmp-xxx），排不了；而且真实 IM 的顺序由服务端保证，
   * 前端只管「历史前插、新消息后追加」，这比每次 sort 更准也更快。
   */
  function appendMessage(convId, msg) {
    const list = messages[convId] || (messages[convId] = [])
    const idx = findIndex(list, msg)
    if (idx >= 0) {
      // 已存在：用新数据覆盖（PENDING → SENT 的回填、撤回状态同步都走这里）
      list[idx] = { ...list[idx], ...msg }
      return false
    }
    list.push(msg)
    return true
  }

  /** 用服务端返回的真实消息替换掉本地临时消息 */
  function replaceByClientId(convId, clientMsgId, serverMsg) {
    const list = messages[convId] || []
    const idx = list.findIndex((m) => m.clientMsgId === clientMsgId)
    if (idx >= 0) {
      list[idx] = { ...serverMsg, isMine: true, status: 'SENT' }
    } else {
      list.push({ ...serverMsg, isMine: true, status: 'SENT' })
    }
  }

  function markStatus(convId, clientMsgId, status) {
    const list = messages[convId] || []
    const m = list.find((x) => x.clientMsgId === clientMsgId)
    if (m) m.status = status
  }

  function patchConversation(convId, patch) {
    const conv = conversations.value.find((c) => String(c.id) === String(convId))
    if (conv) Object.assign(conv, patch)
  }

  function upsertConversation(conv) {
    const idx = conversations.value.findIndex((c) => c.id === conv.id)
    if (idx >= 0) conversations.value[idx] = { ...conversations.value[idx], ...conv }
    else conversations.value.unshift(conv)
  }

  function sortConversations() {
    conversations.value.sort((a, b) => new Date(b.lastMsgAt || 0) - new Date(a.lastMsgAt || 0))
  }

  /* ---------- 加载 ---------- */
  async function loadConversations() {
    const res = await listConversations()
    if (res.code === 0) {
      conversations.value = res.data || []
      sortConversations()
    }
  }

  async function loadFriends() {
    const res = await listFriends()
    if (res.code === 0) friends.value = res.data || []
  }

  async function loadRequests() {
    const res = await listRequests()
    if (res.code === 0) requests.value = res.data || []
  }

  async function refreshUnread() {
    try {
      const res = await unreadTotal()
      if (res.code === 0) unreadSum.value = res.data?.total || 0
    } catch (e) {
      /* 接口还没实现时不要拖垮整个 init */
    }
  }

  /**
   * 打开会话。
   * 产品逻辑：先把「未读起点」记下来（渲染成「以下为新消息」分隔线），再去清未读。
   * 顺序反了就永远看不到那条分隔线——这是真实 IM 的处理方式。
   */
  async function openConversation(convId) {
    const conv = conversations.value.find((c) => String(c.id) === String(convId))
    const unread = conv?.unread || 0

    activeId.value = convId
    if (!messages[convId]) await loadMessages(convId)

    const list = messages[convId] || []
    if (unread > 0 && list.length) {
      const target = list[Math.max(0, list.length - unread)]
      if (target) newLineFrom[convId] = target.id
    }

    if (unread) await readCurrent()
  }

  async function loadMessages(convId, beforeId) {
    loadingHistory.value = true
    try {
      const res = await listMessages(convId, beforeId ? { beforeId, size: 30 } : { size: 30 })
      if (res.code !== 0) return
      const { list, hasMore: more } = res.data
      const sorted = [...(list || [])].sort((a, b) => Number(a.id) - Number(b.id))
      if (beforeId) {
        const merged = [...sorted, ...(messages[convId] || [])]
        messages[convId] = merged
      } else {
        messages[convId] = sorted
      }
      hasMore[convId] = !!more
    } finally {
      loadingHistory.value = false
    }
  }

  /**
   * 往前翻历史。返回本次插入的条数——组件拿到后要补偿 scrollTop，
   * 否则列表会「往上跳一屏」，是真实 IM 里最容易被用户察觉的 bug。
   */
  async function loadMore() {
    const convId = activeId.value
    const list = messages[convId] || []
    if (!convId || !list.length || !hasMore[convId]) return 0
    const before = list.length
    await loadMessages(convId, list[0].id)
    return (messages[convId] || []).length - before
  }

  /* ---------- 发消息：乐观更新 + 状态机 ---------- */

  async function send(content, type = 'TEXT') {
    const convId = activeId.value
    const text = (content || '').trim()
    if (!convId || !text) return false
    if (text.length > 2000) {
      toast.warning('消息内容不能超过 2000 字')
      return false
    }

    const clientMsgId = genId()
    const temp = {
      id: `tmp-${clientMsgId}`,
      clientMsgId,
      conversationId: convId,
      type,
      content: text,
      createdAt: new Date().toISOString(),
      isMine: true,
      status: 'PENDING'
    }

    // 先上屏。用户点了发送就应该立刻看到气泡，而不是等网络。
    appendMessage(convId, temp)
    const preview =
      type === 'IMAGE' ? '[图片]' : type === 'VOICE' ? '[语音]' : type === 'STICKER' ? '[表情]' : text

    const existed = conversations.value.some((c) => String(c.id) === String(convId))
    if (existed) {
      patchConversation(convId, { lastMsgPreview: preview, lastMsgAt: temp.createdAt })
      sortConversations()
    }

    await deliver(convId, temp)

    // 新会话：列表里还没有他，发完重新拉一次，让这条会话出现在左边
    if (!existed) await loadConversations()

    return true
  }

  /** 真正发出去：成功就替换成服务端消息，失败就标记 FAILED（可重试） */
  async function deliver(convId, msg) {
    try {
      const res = await sendMessage(convId, {
        type: msg.type || 'TEXT',
        content: msg.content,
        clientMsgId: msg.clientMsgId
      })
      if (res.code !== 0) throw new Error(res.msg || '发送失败')

      replaceByClientId(convId, msg.clientMsgId, res.data)
      patchConversation(convId, {
        lastMsgPreview: res.data.content,
        lastMsgAt: res.data.createdAt
      })
      sortConversations()

      if (USE_MOCK) scheduleMockReply(convId)
      return true
    } catch (e) {
      markStatus(convId, msg.clientMsgId, 'FAILED')
      toast.error('发送失败，点消息旁的红色感叹号重试')
      return false
    }
  }

  /** 失败重试：复用同一条 clientMsgId，服务端幂等不会存两条 */
  async function retry(msg) {
    const convId = msg.conversationId || activeId.value
    if (!convId) return
    const target = (messages[convId] || []).find((m) => m.clientMsgId === msg.clientMsgId)
    if (!target) return
    target.status = 'PENDING'
    await deliver(convId, target)
  }

  function scheduleMockReply(convId) {
    if (mockTimers[convId]) return
    mockTimers[convId] = setTimeout(() => {
      delete mockTimers[convId]
      const reply = mock.mockReply(convId)
      if (!reply) return
      appendMessage(convId, reply)
      patchConversation(convId, {
        lastMsgPreview: reply.content,
        lastMsgAt: reply.createdAt
      })
      sortConversations()
    }, 1400)
  }

  async function recall(msgId) {
    const res = await recallMessage(msgId)
    if (res.code !== 0) return
    const list = messages[activeId.value] || []
    const msg = list.find((m) => String(m.id) === String(msgId))
    if (msg) msg.recalled = true
    toast.success('已撤回')
  }

  /**
   * 本地删除一条消息。
   * 产品语义跟「撤回」完全不同：撤回是双方都看不到（要打接口、有时限），
   * 删除只从自己的聊天记录里抹掉，对方的记录不受影响 —— 所以这里不调后端。
   * 会话列表的预览顺手往前挪一条，但 lastMsgAt 不动，否则列表会莫名跳位。
   */
  function removeLocal(convId, msgId) {
    const list = messages[convId]
    if (!list) return
    const idx = list.findIndex((m) => String(m.id) === String(msgId))
    if (idx < 0) return
    list.splice(idx, 1)

    const conv = conversations.value.find((c) => String(c.id) === String(convId))
    if (!conv) return
    const last = list[list.length - 1]
    conv.lastMsgPreview = last ? (last.recalled ? '消息已撤回' : last.content) : ''
  }

  /** 标记已读。同一会话 1 秒内只打一次接口——WS 推消息时会频繁触发 */
  async function readCurrent() {
    const convId = activeId.value
    if (!convId) return
    const now = Date.now()
    if (lastReadAt[convId] && now - lastReadAt[convId] < 1000) return
    lastReadAt[convId] = now

    try {
      const res = await markRead(convId)
      if (res.code === 0) {
        patchConversation(convId, { unread: 0 })
        unreadSum.value = Math.max(0, unreadSum.value - (res.data?.cleared || 0))
      }
    } catch (e) {
      /* 已读接口没实现时静默失败：清未读是锦上添花，不该阻断打开会话 */
    }
  }

  /* ---------- 好友 ---------- */
  async function ensureConversation(peerUserId) {
    const res = await createConversation(peerUserId)
    if (res.code !== 0) return null
    const convId = res.data.id
    if (!conversations.value.some((c) => c.id === convId)) {
      await loadConversations()
    }
    await openConversation(convId)
    return convId
  }

  /* ---------- WS 推送 ---------- */
  function onChatPush(payload) {
    const { event, data } = payload || {}

    if (event === 'NEW_MESSAGE') {
      const convId = data.conversationId
      // 关键：自己发的消息服务端也会推回来（多端同步），不能一律当成「对方发的」
      const isMine = String(data.message.fromId) === String(myId.value)
      const msg = { ...data.message, isMine, status: 'SENT' }

      const added = appendMessage(convId, msg)
      patchConversation(convId, {
        lastMsgPreview: msg.content,
        lastMsgAt: msg.createdAt
      })
      sortConversations()

      if (isMine || !added) return // 自己发的、或已存在（靠 clientMsgId 去重），不动未读

      if (convId === activeId.value) {
        readCurrent()
      } else {
        const conv = conversations.value.find((c) => String(c.id) === String(convId))
        if (conv) {
          conv.unread = (conv.unread || 0) + 1
          unreadSum.value += 1
        } else {
          // 新会话：列表里还没有这个人，整份重新拉一次
          loadConversations()
        }
        // 列表上已经有红点和预览，不再额外弹提示，避免同一条信息说两遍
      }
    }

    if (event === 'READ_RECEIPT') {
      const conv = conversations.value.find((c) => c.id === data.conversationId)
      if (conv) conv.peerReadAt = data.readAt
    }
  }

  function onNoticePush(payload) {
    const { event, data } = payload || {}
    if (event === 'FRIEND_REQUEST') {
      // 收到申请：静默刷新申请列表，红点自己会冒出来
      loadRequests()
    }
    if (event === 'FRIEND_ACCEPTED') {
      // 我的申请被同意：静默刷新好友列表 + 会话列表
      loadFriends()
      loadConversations()
    }
    if (event === 'FRIEND_DELETE') {
      // 对方把我删了：静默刷新好友列表 + 会话列表
      loadFriends()
      loadConversations()
    }
    if (event === 'MESSAGE_RECALLED') {
      // 对方撤回了消息：把对应会话里那条消息标成「已撤回」
      const list = messages[data.conversationId] || []
      const msg = list.find((m) => String(m.id) === String(data.messageId))
      if (msg) msg.recalled = true
      // 顺手更新会话列表预览
      const conv = conversations.value.find((c) => String(c.id) === String(data.conversationId))
      if (conv && list.length) {
        const last = list[list.length - 1]
        conv.lastMsgPreview = last.recalled ? '消息已撤回' : last.content
      }
    }
    if (event === 'PRESENCE') {
      // 好友上线/下线：直接改本地好友列表，不用重新拉接口
      const friend = friends.value.find((f) => String(f.userId) === String(data.userId))
      if (friend) {
        friend.online = !!data.online
        if (data.lastActiveAt) friend.lastActiveAt = data.lastActiveAt
      }
      // 会话列表里的 peer 也要同步，聊天页顶部的「在线/离线」才能实时变
      const conv = conversations.value.find((c) => String(c.peer?.userId) === String(data.userId))
      if (conv && conv.peer) {
        conv.peer.online = !!data.online
        if (data.lastActiveAt) conv.peer.lastActiveAt = data.lastActiveAt
      }
    }
  }

  function connectWs() {
    if (USE_MOCK) {
      wsStatus.value = 'mock'
      return
    }
    if (!userStore.token) return
    // 已经连上或正在连，就别重复连
    if (wsStatus.value === 'open') return

    socketConnect(userStore.token, {
      onMessage: (msg) => {
        if (!msg) return
        // 带 event 字段的是「事件通知」（好友申请/同意等），走 onNoticePush
        if (msg.event) {
          onNoticePush(msg)
          return
        }
        // 没 event 字段就是聊天消息，包一层伪装成 onChatPush 的形状
        if (!msg.id) return
        onChatPush({
          event: 'NEW_MESSAGE',
          data: { conversationId: msg.conversationId, message: msg }
        })
      },
      onStatus: (s) => {
        wsStatus.value = s
      }
    })
  }

  function closeWs() {
    socketDisconnect()
    wsStatus.value = 'idle'
  }

  async function init() {
    /* 未读总数接口还没实现，先靠 conversations 里的 unread 本地累加 */
    await Promise.all([loadConversations(), loadFriends(), loadRequests()])
    connectWs()
  }

  function reset() {
    conversations.value = []
    friends.value = []
    requests.value = []
    activeId.value = null
    Object.keys(messages).forEach((k) => delete messages[k])
    Object.keys(hasMore).forEach((k) => delete hasMore[k])
    Object.keys(newLineFrom).forEach((k) => delete newLineFrom[k])
    Object.keys(drafts).forEach((k) => delete drafts[k])
    Object.keys(mockTimers).forEach((k) => {
      clearTimeout(mockTimers[k])
      delete mockTimers[k]
    })
    Object.keys(lastReadAt).forEach((k) => delete lastReadAt[k])
    unreadSum.value = 0
    closeWs()
  }

  /** 草稿：切会话时自动保存 / 恢复 */
  function getDraft(convId) {
    return drafts[convId] || ''
  }

  function setDraft(convId, text) {
    if (!convId) return
    if (text) drafts[convId] = text
    else delete drafts[convId]
  }

  return {
    conversations,
    friends,
    requests,
    activeId,
    messages,
    hasMore,
    loadingHistory,
    wsStatus,
    newLineFrom,
    drafts,
    activeConv,
    activeMessages,
    totalUnread,
    init,
    loadConversations,
    loadFriends,
    loadRequests,
    openConversation,
    loadMore,
    send,
    retry,
    recall,
    removeLocal,
    readCurrent,
    ensureConversation,
    connectWs,
    closeWs,
    reset,
    getDraft,
    setDraft,
    onChatPush,
    onNoticePush
  }
})
