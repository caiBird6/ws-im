/**
 * 内置假数据：后端没启动时也能看界面。
 * 打开开关：.env.development 里 VITE_USE_MOCK=true
 * 关掉开关：改成 false，就真连 8081 后端
 */

const delay = (ms = 180) => new Promise((r) => setTimeout(r, ms))
const uuid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-4)

const nowMs = Date.now()
const ago = (min) => new Date(nowMs - min * 60000).toISOString()

/** mock 的数据本来刷新就还原，但「自己改过的资料」读一次 localStorage 更接近真实体验 */
const cachedMe = (() => {
  try {
    return JSON.parse(localStorage.getItem('im_user') || 'null')
  } catch (e) {
    return null
  }
})()

const state = {
  me: {
    userId: '1001',
    account: 'caibird',
    nickname: cachedMe?.nickname || 'caiBird',
    avatar: cachedMe?.avatar || null,
    region: cachedMe?.region || '浙江 杭州',
    signature: cachedMe?.signature || '在读学生，正在写一个 IM'
  },
  users: [
    { userId: '1002', nickname: '苏叶', account: 'suye', online: true, isFriend: true, region: '浙江 杭州', signature: '图书馆四楼常客，安静看书', friendSince: '2026-09-18T10:24:00+08:00' },
    { userId: '1003', nickname: '张三', account: 'zhangsan', online: true, isFriend: true, region: '江苏 南京', signature: '在写 IM，别催', friendSince: '2026-10-02T19:05:00+08:00' },
    { userId: '1004', nickname: '李四', account: 'lisi', online: false, isFriend: true, region: '广东 深圳', signature: '', friendSince: '2026-10-11T13:40:00+08:00' },
    { userId: '1005', nickname: '王五', account: 'wangwu', online: false, isFriend: false, region: '湖北 武汉', signature: '隔壁班，也在学 Java', friendSince: null },
    { userId: '1006', nickname: '赵六', account: 'zhaoliu', online: true, isFriend: false, region: '四川 成都', signature: '', friendSince: null },
    { userId: '1007', nickname: '陈七', account: 'chenqi', online: true, isFriend: true, region: '北京 海淀', signature: '后端 / 接口文档爱好者', friendSince: '2026-09-25T08:12:00+08:00' },
    { userId: '1008', nickname: '周八', account: 'zhouba', online: false, isFriend: true, region: '陕西 西安', signature: '', friendSince: '2026-10-20T21:33:00+08:00' }
  ],
  friends: ['1002', '1003', '1004', '1007', '1008'],
  requests: [
    {
      id: '501',
      fromUser: { userId: '1005', nickname: '王五' },
      message: '同学你好，我是隔壁班的，也在写 IM',
      status: 'PENDING',
      createdAt: ago(30)
    }
  ],
  conversations: [
    {
      id: '101',
      peerId: '1002',
      lastMsgPreview: '明天图书馆见',
      lastMsgAt: ago(3),
      unread: 1,
      peerReadAt: ago(2)
    },
    {
      id: '103',
      peerId: '1007',
      lastMsgPreview: '接口文档我先看一遍，晚点给你意见',
      lastMsgAt: ago(58),
      unread: 2
    },
    {
      id: '102',
      peerId: '1003',
      lastMsgPreview: '牛啊，回头教教我',
      lastMsgAt: ago(120),
      unread: 0
    },
    {
      id: '104',
      peerId: '1004',
      lastMsgPreview: '那就这样，辛苦了',
      lastMsgAt: ago(300),
      unread: 0,
      peerReadAt: ago(300)
    },
    {
      id: '105',
      peerId: '1008',
      lastMsgPreview: '周五的会改到下午了',
      lastMsgAt: ago(1560),
      unread: 0
    }
  ],
  messages: {
    101: [
      { id: '8990', fromId: '1002', type: 'TEXT', content: '在吗', createdAt: ago(2900) },
      { id: '8991', fromId: '1001', type: 'TEXT', content: '在的，怎么了', createdAt: ago(2898) },
      { id: '8992', fromId: '1002', type: 'TEXT', content: '周末有空吗？想去趟图书馆还书', createdAt: ago(2895) },
      { id: '8993', fromId: '1001', type: 'TEXT', content: '有空，几点呀', createdAt: ago(2890) },
      { id: '8994', fromId: '1002', type: 'TEXT', content: '下午三点，老地方', createdAt: ago(2888) },
      { id: '8995', fromId: '1001', type: 'TEXT', content: '好，那说定了', createdAt: ago(2885) },
      { id: '9001', fromId: '1002', type: 'TEXT', content: '对了，你那个 IM 项目写完了吗', createdAt: ago(16) },
      { id: '9002', fromId: '1001', type: 'TEXT', content: '液态玻璃风格上线了，背景光斑会动', createdAt: ago(15) },
      { id: '9003', fromId: '1002', type: 'TEXT', content: '厉害，回头给我看看', createdAt: ago(14) },
      { id: '9004', fromId: '1001', type: 'TEXT', content: '行，等我部署好发你', createdAt: ago(4) },
      { id: '9005', fromId: '1002', type: 'TEXT', content: '明天图书馆见', createdAt: ago(3) }
    ],
    102: [
      { id: '9101', fromId: '1003', type: 'TEXT', content: '那个 ws-im 你写得怎么样了', createdAt: ago(140) },
      { id: '9102', fromId: '1001', type: 'TEXT', content: '刚把前端搭起来，后端还没动', createdAt: ago(132) },
      { id: '9103', fromId: '1003', type: 'TEXT', content: '牛啊，回头教教我', createdAt: ago(120) }
    ],
    103: [
      { id: '9201', fromId: '1007', type: 'TEXT', content: '你那个接口文档写完了吗', createdAt: ago(70) },
      { id: '9202', fromId: '1001', type: 'TEXT', content: '写完了，11 个接口 + WS 协议那部分都补了', createdAt: ago(66) },
      { id: '9203', fromId: '1007', type: 'TEXT', content: '行，发我一份', createdAt: ago(60) },
      { id: '9204', fromId: '1007', type: 'TEXT', content: '接口文档我先看一遍，晚点给你意见', createdAt: ago(58) }
    ],
    104: [
      { id: '9301', fromId: '1001', type: 'TEXT', content: '那个分页参数用游标还是 offset？', createdAt: ago(320) },
      { id: '9302', fromId: '1004', type: 'TEXT', content: '消息用游标，列表用 offset 就行', createdAt: ago(310) },
      { id: '9303', fromId: '1004', type: 'TEXT', content: '那就这样，辛苦了', createdAt: ago(300) }
    ],
    105: [
      { id: '9401', fromId: '1001', type: 'TEXT', content: '周五几点开会？', createdAt: ago(1580) },
      { id: '9402', fromId: '1008', type: 'TEXT', content: '周五的会改到下午了', createdAt: ago(1560) }
    ]
  },
  nextMsgId: 9500
}

const ok = (data) => ({ code: 0, message: 'ok', data })
const fail = (code, message) => ({ code, message, data: null })
const userOf = (id) => state.users.find((u) => u.userId === id) || { userId: id, nickname: '未知用户' }

export async function register({ account, nickname }) {
  await delay()
  if (!account || !nickname) return fail(10001, '参数校验失败')
  return ok({ userId: String(2000 + Math.floor(Math.random() * 1000)) })
}

export async function login({ account }) {
  await delay()
  if (!account) return fail(10001, '账号不能为空')
  state.me.account = account
  return ok({
    ...state.me,
    token: 'mock.' + uuid() + '.' + uuid()
  })
}

export async function me() {
  await delay(80)
  return ok(state.me)
}

/** 改自己的资料（A5）。只接受昵称 / 签名 / 地区 */
export async function updateMe(payload = {}) {
  await delay(120)
  const patch = {}

  if (typeof payload.nickname === 'string') {
    const n = payload.nickname.trim()
    if (!n) return fail(10001, '昵称不能为空')
    if ([...n].length > 16) return fail(10001, '昵称最多 16 个字')
    patch.nickname = n
  }
  if (typeof payload.signature === 'string') {
    const s = payload.signature.trim()
    if ([...s].length > 60) return fail(10001, '签名最多 60 个字')
    patch.signature = s
  }
  if (typeof payload.region === 'string') {
    const r = payload.region.trim()
    if ([...r].length > 30) return fail(10001, '地区最多 30 个字')
    patch.region = r
  }

  state.me = { ...state.me, ...patch }
  return ok({ ...state.me })
}

export async function searchUsers(keyword = '') {
  await delay()
  const kw = keyword.trim()
  const list = state.users
    .filter((u) => !kw || u.nickname.includes(kw) || u.account.includes(kw))
    .map((u) => ({
      ...u,
      isFriend: state.friends.includes(u.userId),
      hasPendingRequest: state.requests.some(
        (r) => r.status === 'PENDING' && r.fromUser.userId === u.userId
      )
    }))
  return ok(list)
}

/** 单个用户详情：看资料卡时用（B7） */
export async function getUserProfile(userId) {
  await delay(60)
  const u = state.users.find((x) => String(x.userId) === String(userId))
  if (!u) return fail(30001, '用户不存在')
  return ok({
    ...u,
    avatar: u.avatar || null,
    isFriend: state.friends.includes(u.userId)
  })
}

export async function listFriends() {
  await delay()
  const list = state.friends.map((id) => {
    const u = userOf(id)
    return { ...u, online: u.online, lastActiveAt: ago(u.online ? 0 : 180) }
  })
  return ok(list)
}

export async function listRequests() {
  await delay()
  return ok(state.requests.filter((r) => r.status === 'PENDING'))
}

export async function sendFriendRequest({ toUserId, message }) {
  await delay()
  if (toUserId === state.me.userId) return fail(30002, '不能加自己为好友')
  if (state.friends.includes(toUserId)) return fail(30003, '你们已经是好友了')
  if (state.requests.some((r) => r.fromUser.userId === toUserId && r.status === 'PENDING')) {
    return fail(30004, '已有待处理的好友申请')
  }
  const req = {
    id: String(600 + state.requests.length),
    fromUser: { userId: state.me.userId, nickname: state.me.nickname },
    message: message || null,
    status: 'PENDING',
    createdAt: new Date().toISOString()
  }
  state.requests.push(req)
  return ok({ requestId: req.id })
}

export async function handleRequest(id, action) {
  await delay()
  const req = state.requests.find((r) => r.id === id)
  if (!req) return fail(10003, '申请不存在')
  if (req.status !== 'PENDING') return fail(30006, '该申请已处理')
  req.status = action === 'ACCEPT' ? 'ACCEPTED' : 'REJECTED'
  if (action === 'ACCEPT') {
    const peer = req.fromUser.userId
    if (!state.friends.includes(peer)) {
      state.friends.push(peer)
    }
  }
  return ok(null)
}

export async function deleteFriend(friendId) {
  await delay()
  state.friends = state.friends.filter((id) => id !== friendId)
  return ok(null)
}

export async function listConversations() {
  await delay()
  const list = [...state.conversations]
    .sort((a, b) => new Date(b.lastMsgAt) - new Date(a.lastMsgAt))
    .map((c) => {
      const u = userOf(c.peerId)
      return {
        id: c.id,
        peer: { userId: u.userId, nickname: u.nickname, avatar: u.avatar || null, online: u.online },
        lastMsgPreview: c.lastMsgPreview,
        lastMsgAt: c.lastMsgAt,
        unread: c.unread,
        peerReadAt: c.peerReadAt || null
      }
    })
  return ok(list)
}

export async function createConversation({ peerUserId }) {
  await delay()
  if (!state.friends.includes(peerUserId)) return fail(40003, '你们还不是好友，无法发起会话')
  let conv = state.conversations.find((c) => c.peerId === peerUserId)
  if (!conv) {
    conv = {
      id: String(100 + state.conversations.length + 1),
      peerId: peerUserId,
      lastMsgPreview: null,
      lastMsgAt: new Date().toISOString(),
      unread: 0
    }
    state.conversations.push(conv)
    state.messages[conv.id] = []
  }
  return ok({ id: conv.id })
}

export async function listMessages(convId, { beforeId, afterId, size = 30 } = {}) {
  await delay()
  const all = state.messages[convId] || []
  let list
  if (afterId) {
    list = all.filter((m) => Number(m.id) > Number(afterId)).slice(0, 100)
  } else if (beforeId) {
    list = all.filter((m) => Number(m.id) < Number(beforeId)).slice(-size)
  } else {
    list = all.slice(-size)
  }
  return ok({
    list: list.map((m) => ({ ...m, recalled: !!m.recalled, isMine: m.fromId === state.me.userId })),
    hasMore: !!beforeId && list.length === size,
    nextCursor: list.length ? list[0].id : null
  })
}

export async function sendMessage(convId, { type = 'TEXT', content, clientMsgId }) {
  await delay(120)
  const conv = state.conversations.find((c) => c.id === convId)
  if (!conv) return fail(40001, '会话不存在')
  const msg = {
    id: String(++state.nextMsgId),
    fromId: state.me.userId,
    type,
    content,
    clientMsgId: clientMsgId || uuid(),
    createdAt: new Date().toISOString()
  }
  ;(state.messages[convId] = state.messages[convId] || []).push(msg)
  conv.lastMsgPreview = content
  conv.lastMsgAt = msg.createdAt
  return ok({ ...msg, isMine: true })
}

export async function markRead(convId) {
  await delay(80)
  const conv = state.conversations.find((c) => c.id === convId)
  const cleared = conv ? conv.unread : 0
  if (conv) conv.unread = 0
  return ok({ cleared })
}

export async function recallMessage(msgId) {
  await delay()
  for (const convId of Object.keys(state.messages)) {
    const msg = state.messages[convId].find((m) => m.id === msgId)
    if (msg) {
      if (msg.fromId !== state.me.userId) return fail(40008, '只能撤回自己发送的消息')
      msg.recalled = true
      return ok(null)
    }
  }
  return fail(10003, '消息不存在')
}

export async function unreadTotal() {
  await delay(60)
  return ok({ total: state.conversations.reduce((s, c) => s + c.unread, 0) })
}

/** 模拟「对方回消息」：mock 模式下由 store 调用 */
export function mockReply(convId) {
  const conv = state.conversations.find((c) => c.id === convId)
  if (!conv) return null
  const pool = ['嗯嗯', '好的呀', '收到', '哈哈哈', '那就这么说定了', '我先去吃饭了，晚点聊']
  const msg = {
    id: String(++state.nextMsgId),
    fromId: conv.peerId,
    type: 'TEXT',
    content: pool[Math.floor(Math.random() * pool.length)],
    createdAt: new Date().toISOString()
  }
  ;(state.messages[convId] = state.messages[convId] || []).push(msg)
  conv.lastMsgPreview = msg.content
  conv.lastMsgAt = msg.createdAt
  // 对方都回你消息了，说明他一定看到了你前面那条 —— 真实产品的已读就是这么推进的
  conv.peerReadAt = msg.createdAt
  return { ...msg, isMine: false }
}
