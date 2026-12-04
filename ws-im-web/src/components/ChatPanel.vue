<script setup>
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import { confirm, toast } from '@/utils/ui'
import { addSticker, deleteFriend, getUserProfile, listStickers, removeSticker, uploadFile } from '@/api'
import Avatar from '@/components/Avatar.vue'
import ActionSheet from '@/components/ActionSheet.vue'
import UserProfileCard from '@/components/UserProfileCard.vue'

const props = defineProps({
  convId: { type: String, default: '' },
  /** 窄屏时才有返回按钮 */
  compact: { type: Boolean, default: false }
})

const router = useRouter()
const chatStore = useChatStore()
const userStore = useUserStore()

const listRef = ref(null)
const inputRef = ref(null)

/** 常用表情，不做分类和搜索 */
const EMOJIS = [
  '😀', '😃', '😄', '😁', '😆', '😅', '😂', '🤣', '😊', '😇', '🙂', '🙃',
  '😉', '😌', '😍', '🥰', '😘', '😗', '😙', '😚', '😋', '😛', '😝', '😜',
  '🤪', '🤨', '🧐', '🤓', '😎', '🥳', '😏', '😒', '😞', '😔', '😟', '😕',
  '🙁', '😣', '😖', '😫', '😩', '🥺', '😢', '😭', '😤', '😠', '🤬', '🤗'
]

const emojiOpen = ref(false)

/**
 * 贴图：三套开源 emoji 图，都可以商用。
 * Twemoji CC-BY 4.0 / OpenMoji CC BY-SA 4.0 / Noto Emoji Apache 2.0
 * 图存在 public/stickers/<风格>/<codepoint>.png
 */
const STICKER_STYLES = [
  { key: 'twemoji', label: '扁平' },
  { key: 'openmoji', label: '手绘' },
  { key: 'google', label: '圆润' }
]

const STICKER_CODES = [
  '1f602', '1f62d', '1f970', '1f60d', '1f914', '1f60e',
  '1f973', '1f624', '1f917', '1f634', '1f92f', '1f631',
  '1f97a', '1f621', '1f923', '1f607', '1f643', '1f60f',
  '1f922', '1f921', '1f480', '1f525', '1f4af', '1f44f'
]

const stickerStyle = ref('twemoji')

function stickerUrl(code, style) {
  return `/stickers/${style || stickerStyle.value}/${code}.png`
}

/** 贴图内容可能是本地相对路径，也可能是收藏时存的 OSS 绝对地址 */
function isImgContent(v) {
  const t = String(v || '')
  return t.startsWith('http://') || t.startsWith('https://') || t.startsWith('/')
}


async function sendSticker(content) {
  emojiOpen.value = false
  await chatStore.send(content, 'STICKER')
}

/* ---------- 我的表情 ---------- */
const emojiTab = ref('emoji')
const stickers = ref([])
const stickerLoading = ref(false)
const stickerFileRef = ref(null)

async function loadStickers() {
  stickerLoading.value = true
  try {
    const res = await listStickers()
    stickers.value = res.code === 0 ? res.data || [] : []
  } catch (e) {
    // 接口还没实现时列表就是空的，不弹错
    stickers.value = []
  } finally {
    stickerLoading.value = false
  }
}

function switchToMine() {
  emojiTab.value = 'mine'
  loadStickers()
}

function pickSticker() {
  stickerFileRef.value?.click()
}

/** 选图 → 传 OSS → 记进「我的表情」 */
async function onPickSticker(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 10 * 1024 * 1024) {
    toast.warning('图片不能超过 10MB')
    return
  }
  try {
    const up = await uploadFile(file)
    if (up.code !== 0) throw new Error(up.message || '上传失败')
    const add = await addSticker(up.data)
    if (add.code !== 0) throw new Error(add.message || '添加失败')
    await loadStickers()
  } catch (err) {
    toast.error(err.message || '添加表情失败')
  }
}

/** 右键删掉一个表情 */
async function deleteSticker(st) {
  try {
    const res = await removeSticker(st.id)
    if (res.code !== 0) throw new Error(res.message || '删除失败')
    stickers.value = stickers.value.filter((x) => x.id !== st.id)
  } catch (err) {
    toast.error(err.message || '删除失败')
  }
}
const fileRef = ref(null)

/* ---------- 语音 ---------- */
const recording = ref(false)
const recordSec = ref(0)
const playingId = ref(null)
let recorder = null
let recChunks = []
let recTimer = null
let audioEl = null

async function toggleRecord() {
  if (recording.value) return stopRecord(false)
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    recorder = new MediaRecorder(stream)
    recChunks = []
    recorder.ondataavailable = (e) => e.data.size && recChunks.push(e.data)
    recorder.start()
    recording.value = true
    recordSec.value = 0
    recTimer = setInterval(() => {
      recordSec.value += 1
      if (recordSec.value >= 60) stopRecord(false)
    }, 1000)
  } catch (err) {
    toast.error('拿不到麦克风权限')
  }
}

async function stopRecord(cancel) {
  if (!recorder) return
  clearInterval(recTimer)
  const sec = recordSec.value
  const rec = recorder
  recorder = null
  recording.value = false

  await new Promise((resolve) => {
    rec.onstop = resolve
    rec.stop()
  })
  rec.stream.getTracks().forEach((t) => t.stop())

  if (cancel) return
  if (sec < 1) {
    toast.warning('太快了，说点什么再发')
    return
  }

  try {
    const blob = new Blob(recChunks, { type: 'audio/webm' })
    const file = new File([blob], `voice-${Date.now()}.webm`, { type: 'audio/webm' })
    const res = await uploadFile(file)
    if (res.code !== 0) throw new Error(res.message || '上传失败')
    // content 约定成 "URL|秒数"，渲染时按竖线拆
    await chatStore.send(`${res.data}|${sec}`, 'VOICE')
  } catch (err) {
    toast.error(err.message || '语音发送失败')
  }
}

function voiceUrl(m) {
  return String(m.content || '').split('|')[0]
}

function voiceSec(m) {
  return Number(String(m.content || '').split('|')[1] || 0)
}

function togglePlay(m) {
  if (playingId.value === m.id) {
    audioEl?.pause()
    playingId.value = null
    return
  }
  if (!audioEl) audioEl = new Audio()
  audioEl.src = voiceUrl(m)
  audioEl.play().catch(() => toast.error('播放失败'))
  playingId.value = m.id
  audioEl.onended = () => (playingId.value = null)
}

function pickImage() {
  fileRef.value?.click()
}

/** 选图 → 传 OSS → 发一条 IMAGE 消息。content 存的就是图片的 URL */
async function onPickImage(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 10 * 1024 * 1024) {
    toast.warning('图片不能超过 10MB')
    return
  }
  try {
    const res = await uploadFile(file)
    if (res.code !== 0) throw new Error(res.message || '上传失败')
    await chatStore.send(res.data, 'IMAGE')
  } catch (err) {
    toast.error(err.message || '图片发送失败')
  }
}

/** 插到光标处，不是尾部 —— 用户可能在改一句话中间的表情 */
function insertEmoji(e) {
  const el = inputRef.value
  const start = el?.selectionStart ?? draft.value.length
  const end = el?.selectionEnd ?? start
  draft.value = draft.value.slice(0, start) + e + draft.value.slice(end)
  nextTick(() => {
    el?.focus()
    if (el) el.selectionStart = el.selectionEnd = start + e.length
  })
}
const loadingMore = ref(false)

const TIME_GAP_MS = 5 * 60 * 1000
const RECALL_WINDOW_MS = 2 * 60 * 1000
const LONG_PRESS_MS = 420

const peer = computed(() => chatStore.activeConv?.peer || {})
const myName = computed(() => userStore.profile?.nickname || '我')
const myAvatar = computed(() => userStore.profile?.avatar || '')

/** 顶部状态文案：在线 → 在线；离线 → 最后活跃时间 */
const peerStateText = computed(() => {
  if (peer.value.online) return '在线'
  const t = peer.value.lastActiveAt
  if (!t) return '离线'
  const d = dayjs(t)
  if (!d.isValid()) return '离线'
  const diffMin = dayjs().diff(d, 'minute')
  if (diffMin < 1) return '刚刚活跃'
  if (diffMin < 60) return `${diffMin}分钟前活跃`
  const diffHour = dayjs().diff(d, 'hour')
  if (diffHour < 24) return `${diffHour}小时前活跃`
  const diffDay = dayjs().diff(d, 'day')
  if (diffDay < 7) return `${diffDay}天前活跃`
  return d.format('M月D日活跃')
})

const draft = computed({
  get: () => (props.convId ? chatStore.drafts[props.convId] || '' : ''),
  set: (v) => chatStore.setDraft(props.convId, v)
})
const canSend = computed(() => !!draft.value.trim())

/* ============ 长按 / 右键菜单 ============ */

const sheet = reactive({ visible: false, msg: null })
const press = { timer: null, x: 0, y: 0 }

function pointOf(e) {
  const t = e.touches?.[0] || e.changedTouches?.[0] || e
  return { x: t.clientX, y: t.clientY }
}

function clearPress() {
  clearTimeout(press.timer)
  press.timer = null
}

function onPressStart(e, msg) {
  if (msg.recalled) return
  if (e.type === 'mousedown' && e.button !== 0) return
  const p = pointOf(e)
  press.x = p.x
  press.y = p.y
  clearPress()
  press.timer = setTimeout(() => {
    openSheet(msg)
    if (navigator.vibrate) navigator.vibrate(12)
  }, LONG_PRESS_MS)
}

function onPressMove(e) {
  if (!press.timer) return
  const p = pointOf(e)
  if (Math.abs(p.x - press.x) > 10 || Math.abs(p.y - press.y) > 10) clearPress()
}

function onContextMenu(e, msg) {
  if (msg.recalled) return
  e.preventDefault()
  openSheet(msg)
}

function openSheet(msg) {
  sheet.msg = msg
  sheet.visible = true
}

const sheetTitle = computed(() => {
  const m = sheet.msg
  if (!m) return ''
  if (m.type === 'IMAGE') return '[图片]'
  if (m.type === 'VOICE') return '[语音]'
  if (m.type === 'STICKER') return '[表情]'
  return m.content.length > 36 ? m.content.slice(0, 36) + '…' : m.content
})

/** 距撤回时限还剩多久（毫秒），负数代表已经过期 */
function recallLeft(m) {
  return RECALL_WINDOW_MS - (Date.now() - new Date(m.createdAt).getTime())
}

/**
 * 菜单三项固定：复制 / 撤回 / 删除。
 * 撤回只给自己的消息（别人的消息本来也撤不了），过期了留着但标灰提示。
 */
const sheetActions = computed(() => {
  const m = sheet.msg
  if (!m) return []
  const list = []
  // 图片可以收进「我的表情」——微信就是这么攒表情包的
  if (m.type === 'IMAGE') list.push({ key: 'stick', label: '添加到表情' })
  list.push({ key: 'copy', label: '复制' })
  if (m.isMine) {
    const left = recallLeft(m)
    list.push({
      key: 'recall',
      label: '撤回',
      hint: left > 0 ? '' : '超过 2 分钟'
    })
  }
  list.push({ key: 'delete', label: '删除', danger: true })
  return list
})

async function onSheetPick(key) {
  const m = sheet.msg
  if (!m) return
  if (key === 'stick') await addToStickers(m)
  else if (key === 'copy') await doCopy(m)
  else if (key === 'recall') {
    if (recallLeft(m) <= 0) {
      toast.warning('发送超过 2 分钟，撤不回了')
      return
    }
    await chatStore.recall(m.id)
  } else if (key === 'delete') chatStore.removeLocal(props.convId, m.id)
}

async function addToStickers(m) {
  try {
    const res = await addSticker(m.content)
    if (res.code !== 0) throw new Error(res.message || '添加失败')
    toast.success('已添加到表情')
  } catch (err) {
    toast.error(err.message || '添加失败，请稍后再试')
  }
}

async function doCopy(m) {
  try {
    await navigator.clipboard.writeText(m.content)
  } catch (e) {
    const ta = document.createElement('textarea')
    ta.value = m.content
    ta.style.cssText = 'position:fixed;opacity:0;pointer-events:none'
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    document.body.removeChild(ta)
  }
  toast.success('已复制')
}

/* ============ 时间 / 行数据 ============ */

function formatDivider(t) {
  if (!t) return ''
  const d = dayjs(t)
  const now = dayjs()
  if (d.isSame(now, 'day')) return d.format('HH:mm')
  if (d.isSame(now.subtract(1, 'day'), 'day')) return `昨天 ${d.format('HH:mm')}`
  if (d.isSame(now, 'year')) return d.format('M月D日 HH:mm')
  return d.format('YYYY年M月D日 HH:mm')
}

const messageRows = computed(() => {
  const cid = chatStore.activeId
  const rows = []
  let lastTs = 0
  for (const m of chatStore.activeMessages) {
    const ts = new Date(m.createdAt).getTime()
    if (!lastTs || Math.abs(ts - lastTs) > TIME_GAP_MS) {
      rows.push({ type: 'time', key: `t-${m.id}`, text: formatDivider(m.createdAt) })
    }
    if (cid && String(chatStore.newLineFrom[cid]) === String(m.id)) {
      rows.push({ type: 'new', key: `n-${m.id}` })
    }
    rows.push({ type: 'msg', key: `m-${m.id}`, msg: m })
    lastTs = ts
  }
  return rows
})

/** 连续同一个人说话时，只在第一条显示头像 */
function showAvatar(i) {
  const cur = messageRows.value[i]
  if (!cur || !cur.msg) return false
  for (let j = i - 1; j >= 0; j--) {
    const prev = messageRows.value[j]
    if (prev.type === 'msg') {
      return String(prev.msg.fromId) !== String(cur.msg.fromId)
    }
  }
  return true
}

const lastMineId = computed(() => {
  const list = chatStore.activeMessages
  for (let i = list.length - 1; i >= 0; i--) {
    if (list[i].isMine && !list[i].recalled) return list[i].id
  }
  return null
})

function isReadByPeer(m) {
  const t = chatStore.activeConv?.peerReadAt
  if (!t || !m.isMine) return false
  return new Date(t).getTime() >= new Date(m.createdAt).getTime()
}

/* ============ 滚动 ============ */

async function scrollOnOpen() {
  await nextTick()
  const el = listRef.value
  if (!el) return
  const line = el.querySelector('.new-line')
  if (line) {
    const lr = line.getBoundingClientRect()
    const er = el.getBoundingClientRect()
    el.scrollTop += lr.top - er.top - 40
  } else {
    el.scrollTop = el.scrollHeight
  }
  // 图片是异步加载的，落进 DOM 之后内容才变高。
  // 分三次补到底：一次给同步渲染，两次给图片加载完的高度增长。
  const pinBottom = () => {
    const box = listRef.value
    if (!box) return
    box.scrollTop = box.scrollHeight
  }
  setTimeout(pinBottom, 80)
  setTimeout(pinBottom, 400)
  setTimeout(pinBottom, 900)
}

function scrollToBottom() {
  nextTick(() => {
    if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
  })
}

async function onLoadMore() {
  const el = listRef.value
  if (!el || loadingMore.value) return
  loadingMore.value = true
  const oldH = el.scrollHeight
  const oldTop = el.scrollTop
  try {
    await chatStore.loadMore()
    await nextTick()
    el.scrollTop = el.scrollHeight - oldH + oldTop
  } finally {
    loadingMore.value = false
  }
}

function onScroll() {
  const el = listRef.value
  if (el && el.scrollTop < 32) onLoadMore()
}

/* ============ 发送 ============ */

function autoGrow() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 108) + 'px'
}

async function doSend() {
  const text = draft.value.trim()
  if (!text) return
  draft.value = ''
  await nextTick()
  autoGrow()
  await chatStore.send(text)
}

function onEnter(e) {
  if (e.shiftKey) return
  e.preventDefault()
  if (!e.isComposing) doSend()
}

async function onRetry(m) {
  await chatStore.retry(m)
}

function onBack() {
  router.push('/chats')
}

/* ============ 生命周期 ============ */

watch(
  () => chatStore.activeMessages.at(-1)?.id,
  async () => {
    // 必须等 DOM 渲染完再量高度，否则拿到的是新消息进 DOM 之前的 scrollHeight
    await nextTick()
    const el = listRef.value
    if (!el) return
    const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 160
    if (nearBottom) el.scrollTop = el.scrollHeight
  }
)

watch(draft, () => nextTick(autoGrow))

watch(
  () => props.convId,
  async (id) => {
    if (!id) return
    await chatStore.openConversation(String(id))
    await scrollOnOpen()
    await nextTick()
    autoGrow()
  }
)

/* ============ 点头像看资料卡 ============ */

const profile = reactive({ open: false, user: null, loading: false })

/**
 * 先拿会话里已有的 peer 字段把卡片渲染出来（零等待），
 * 再拉一次用户详情补 account / signature —— 跟微信一样，点头像立刻有反馈。
 */
async function openProfile() {
  const base = peer.value
  if (!base?.userId) return
  profile.user = { ...base, isFriend: true }
  profile.open = true
  profile.loading = true
  try {
    const res = await getUserProfile(base.userId)
    if (res.code === 0 && res.data) profile.user = { ...base, ...res.data }
  } catch (e) {
    /* 拉不到详情就用 peer 里的字段，不影响看卡片 */
  } finally {
    profile.loading = false
  }
}

function closeProfile() {
  profile.open = false
  profile.user = null
}

/** 资料卡里点「删除好友」：确认后删，然后回到空态 */
async function onRemoveFriend(u) {
  try {
    await confirm(`删除后聊天记录不会消失，但你们不再是好友。确定删除「${u.nickname}」吗？`, '删除好友', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  const res = await deleteFriend(u.userId)
  if (res.code === 0) {
    toast.success('已删除')
    closeProfile()
    await chatStore.loadFriends()
    await chatStore.loadConversations()
    router.push('/chats')
  }
}

function onEsc(e) {
  if (e.key === 'Escape' && profile.open) closeProfile()
}

onMounted(async () => {
  window.addEventListener('keydown', onEsc)
  try {
    if (!userStore.profile) await userStore.fetchMe()
    if (!chatStore.conversations.length) await chatStore.init()
    chatStore.connectWs()
    if (props.convId) {
      await chatStore.openConversation(String(props.convId))
      await scrollOnOpen()
    }
    await nextTick()
    autoGrow()
  } catch (e) {
    toast.error('会话加载失败')
  }
})

onUnmounted(() => {
  clearPress()
  window.removeEventListener('keydown', onEsc)
  audioEl?.pause()
  if (recorder) {
    recorder.stream.getTracks().forEach((t) => t.stop())
    recorder = null
  }
  clearInterval(recTimer)
})

defineExpose({ scrollToBottom })
</script>

<template>
  <section class="chat">
    <header class="chat-head">
      <button v-if="compact" class="back" @click="onBack">
        <svg viewBox="0 0 24 24" width="19" height="19">
          <path d="M15 5l-7 7 7 7" stroke="currentColor" stroke-width="1.9" fill="none" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </button>

      <Avatar :name="peer.nickname" :src="peer.avatar" :size="36" :online="!!peer.online" show-online />

      <div class="who">
        <div class="name">{{ peer.nickname || '聊天' }}</div>
        <div class="state" :class="{ 'has-online': peer.online }">
          <i class="dot" :class="peer.online ? 'on' : 'off'"></i>{{ peerStateText }}
        </div>
      </div>

      <div class="spacer"></div>

      <button v-if="!compact" class="close" title="关闭会话" @click="onBack">
        <svg viewBox="0 0 24 24" width="16" height="16">
          <path d="M6.5 6.5l11 11M17.5 6.5l-11 11" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
        </svg>
      </button>
    </header>

    <div ref="listRef" class="msg-scroll" @scroll="onScroll" @contextmenu.prevent>
      <div v-if="chatStore.hasMore[chatStore.activeId]" class="load-more">
        <button class="link" :disabled="loadingMore" @click="onLoadMore">
          {{ loadingMore ? '加载中…' : '查看更早的消息' }}
        </button>
      </div>

      <template v-for="(row, i) in messageRows" :key="row.key">
        <div v-if="row.type === 'time'" class="time-line"><span>{{ row.text }}</span></div>

        <div v-else-if="row.type === 'new'" class="new-line"><span>以下为新消息</span></div>

        <div v-else-if="row.msg.recalled" class="sys-line">
          {{ row.msg.isMine ? '你' : peer.nickname }} 撤回了一条消息
        </div>

        <div v-else class="row" :class="{ mine: row.msg.isMine }">
          <!-- 连续同一个人说话时只有第一条带头像，其余用等宽占位撑住对齐 -->
          <button
            v-if="!row.msg.isMine && showAvatar(i)"
            class="avatar-hit"
            title="查看资料"
            @click="openProfile"
          >
            <Avatar :name="peer.nickname" :src="peer.avatar" :size="38" :radius="0.18" />
          </button>
          <Avatar
            v-else-if="row.msg.isMine && showAvatar(i)"
            :name="myName"
            :src="myAvatar"
            :size="38"
            :radius="0.18"
          />
          <span v-else class="avatar-space"></span>

          <div class="wrap">
            <div
              class="bubble"
              :class="{ 'img-bubble': row.msg.type === 'IMAGE' || row.msg.type === 'STICKER' }"
              @touchstart="onPressStart($event, row.msg)"
              @touchmove="onPressMove"
              @touchend="clearPress"
              @touchcancel="clearPress"
              @mousedown="onPressStart($event, row.msg)"
              @mousemove="onPressMove"
              @mouseup="clearPress"
              @mouseleave="clearPress"
              @contextmenu="onContextMenu($event, row.msg)"
            >
              <img v-if="row.msg.type === 'IMAGE'" :src="row.msg.content" class="bubble-img" alt="" />
              <div v-else-if="row.msg.type === 'VOICE'" class="voice" @click="togglePlay(row.msg)">
                <span class="v-play">{{ playingId === row.msg.id ? '❚❚' : '▶' }}</span>
                <span class="v-bars"><i></i><i></i><i></i></span>
                <span class="v-sec">{{ voiceSec(row.msg) }}″</span>
              </div>
              <div v-else-if="row.msg.type === 'STICKER'" class="sticker">
                <img v-if="isImgContent(row.msg.content)" :src="row.msg.content" class="sticker-img" alt="" />
                <template v-else>{{ row.msg.content }}</template>
              </div>
              <template v-else>{{ row.msg.content }}</template>
            </div>

            <span v-if="row.msg.status === 'PENDING'" class="pending">
              <i></i><i></i><i></i>
            </span>

            <button
              v-if="row.msg.status === 'FAILED'"
              class="fail"
              title="发送失败，点击重试"
              @click.stop="onRetry(row.msg)"
            >
              !
            </button>

            <span v-if="row.msg.id === lastMineId && isReadByPeer(row.msg)" class="read">已读</span>
          </div>
        </div>
      </template>

      <div v-if="!chatStore.activeMessages.length" class="empty">
        <svg viewBox="0 0 24 24" width="28" height="28">
          <path
            d="M20.5 11.6a7.9 7.9 0 0 1-8.2 7.9 8.6 8.6 0 0 1-3.6-.8L4 20l1.3-4.4a7.7 7.7 0 0 1-1.1-4A7.9 7.9 0 0 1 12.4 4h.4a7.9 7.9 0 0 1 7.7 7.6z"
            fill="none"
            stroke="currentColor"
            stroke-width="1.4"
            stroke-linecap="round"
            stroke-linejoin="round"
          />
        </svg>
        <p>还没有消息</p>
        <span>从下面开始第一句</span>
      </div>
    </div>

    <footer class="composer">
      <div v-if="recording" class="field rec-field">
        <span class="rec-dot"></span>
        <span class="rec-sec">{{ recordSec }}″</span>
        <span class="rec-hint">再点一下发送</span>
        <button type="button" class="rec-cancel" @click="stopRecord(true)">取消</button>
        <button type="button" class="send rec-ok" @click="stopRecord(false)">
          <svg viewBox="0 0 24 24" width="15" height="15">
            <path d="M5 12.5l5 5L19 7" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
      </div>
      <div v-else class="field">
        <button type="button" class="tool" title="表情" @click.stop="emojiOpen = !emojiOpen">
          <svg viewBox="0 0 24 24" width="20" height="20">
            <circle cx="12" cy="12" r="8.5" fill="none" stroke="currentColor" stroke-width="1.5" />
            <path
              d="M8.8 14.4c.7 1.1 1.9 1.8 3.2 1.8s2.5-.7 3.2-1.8"
              fill="none"
              stroke="currentColor"
              stroke-width="1.5"
              stroke-linecap="round"
            />
            <circle cx="9.2" cy="10" r="1.05" fill="currentColor" />
            <circle cx="14.8" cy="10" r="1.05" fill="currentColor" />
          </svg>
        </button>
        <button type="button" class="tool" title="图片" @click="pickImage">
          <svg viewBox="0 0 24 24" width="20" height="20">
            <rect x="3.5" y="5" width="17" height="14" rx="3.2" fill="none" stroke="currentColor" stroke-width="1.5" />
            <circle cx="9" cy="10" r="1.6" fill="currentColor" />
            <path
              d="M4.8 17.2l4.4-4.4 3 3 2.3-2.3 4.7 4.7"
              fill="none"
              stroke="currentColor"
              stroke-width="1.5"
              stroke-linecap="round"
              stroke-linejoin="round"
            />
          </svg>
        </button>
        <input ref="fileRef" type="file" accept="image/*" class="file-input" @change="onPickImage" />
        <button type="button" class="tool" title="语音" @click="toggleRecord">
          <svg viewBox="0 0 24 24" width="20" height="20">
            <rect x="9" y="3" width="6" height="11" rx="3" fill="none" stroke="currentColor" stroke-width="1.5" />
            <path d="M5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
          </svg>
        </button>
        <textarea
          ref="inputRef"
          v-model="draft"
          class="input"
          rows="1"
          maxlength="2000"
          placeholder="输入消息…"
          @keydown.enter="onEnter"
        ></textarea>
        <button class="send" :disabled="!canSend" @click="doSend">
          <svg viewBox="0 0 24 24" width="16" height="16">
            <path d="M4 11.5l16-7.5-7.5 16-2.2-6.3L4 11.5z" fill="currentColor" />
          </svg>
        </button>
      </div>

      <div v-if="emojiOpen" class="emoji-mask" @click="emojiOpen = false"></div>
      <div v-if="emojiOpen" class="emoji-panel">
        <div class="panel-tabs">
          <button type="button" :class="{ on: emojiTab === 'emoji' }" @click="emojiTab = 'emoji'">表情</button>
          <button type="button" :class="{ on: emojiTab === 'sticker' }" @click="emojiTab = 'sticker'">贴图</button>
          <button type="button" :class="{ on: emojiTab === 'mine' }" @click="switchToMine">我的</button>
        </div>

        <template v-if="emojiTab === 'emoji'">
          <div class="emoji-grid">
            <button v-for="e in EMOJIS" :key="e" type="button" @click="insertEmoji(e)">{{ e }}</button>
          </div>
        </template>

        <template v-else-if="emojiTab === 'sticker'">
          <div class="style-row">
            <button
              v-for="st in STICKER_STYLES"
              :key="st.key"
              type="button"
              :class="{ on: stickerStyle === st.key }"
              @click="stickerStyle = st.key"
            >
              {{ st.label }}
            </button>
          </div>
          <div class="sticker-grid">
            <button
              v-for="c in STICKER_CODES"
              :key="c"
              type="button"
              @click="sendSticker(stickerUrl(c))"
            >
              <img :src="stickerUrl(c)" alt="" />
            </button>
          </div>
        </template>

        <template v-else>
          <div class="mine-grid">
            <button
              v-for="st in stickers"
              :key="st.id"
              type="button"
              class="mine-item"
              title="点击发送，右键删除"
              @click="sendSticker(st.url)"
              @contextmenu.prevent="deleteSticker(st)"
            >
              <img :src="st.url" alt="" />
            </button>
            <button type="button" class="mine-add" title="上传图片当表情" @click="pickSticker">+</button>
          </div>
          <p v-if="!stickers.length && !stickerLoading" class="mine-empty">
            还没有收藏，点 + 传一张图
          </p>
          <input ref="stickerFileRef" type="file" accept="image/*" class="file-input" @change="onPickSticker" />
        </template>
      </div>
    </footer>

    <ActionSheet
      v-model:visible="sheet.visible"
      :title="sheetTitle"
      :actions="sheetActions"
      @pick="onSheetPick"
    />

    <!-- 点对方头像弹出的资料卡 -->
    <transition name="pf">
      <div v-if="profile.open" class="pf-mask" @click.self="closeProfile">
        <div class="pf-box">
          <button class="pf-close" title="关闭" @click="closeProfile">
            <svg viewBox="0 0 24 24" width="15" height="15">
              <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" />
            </svg>
          </button>
          <UserProfileCard
            :user="profile.user"
            :loading="profile.loading"
            @chat="closeProfile"
            @remove="onRemoveFriend"
          />
        </div>
      </div>
    </transition>
  </section>
</template>

<style scoped>
.chat {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

/* ---------- 顶部 ---------- */
.chat-head {
  flex: none;
  height: 62px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 20px;
  border-bottom: 1px solid var(--line);
  background: var(--surface);
  position: relative;
  z-index: 2;
}

.back {
  width: 30px;
  height: 30px;
  margin-left: -8px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.back:hover {
  background: rgba(0, 0, 0, 0.04);
  color: var(--text);
}

.who {
  min-width: 0;
}

.name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text);
  letter-spacing: 0.2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.state {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1;
}

.state.has-online {
  color: var(--online);
  font-weight: 600;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #c6c0b4;
  display: inline-block;
  transition: background 0.2s, box-shadow 0.2s;
}
.dot.on {
  background: var(--online);
  box-shadow: 0 0 0 2px rgba(79, 138, 99, 0.22), 0 0 5px rgba(79, 138, 99, 0.55);
}

.spacer {
  flex: 1;
}

.close {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.04);
  color: var(--text-3);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.16s;
}

.close:hover {
  background: rgba(0, 0, 0, 0.055);
  color: var(--text);
}

/* ---------- 消息区 ---------- */
.msg-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  overscroll-behavior: contain;
  padding: 18px 24px 10px;
  display: flex;
  flex-direction: column;
  background: var(--surface-2);
  /* 顶部渐隐：滚到一半的消息淡出，不会出现一条硬切的横条 */
  mask-image: linear-gradient(to bottom, transparent 0, #000 26px);
  -webkit-mask-image: linear-gradient(to bottom, transparent 0, #000 26px);
}

.msg-scroll::before {
  content: '';
  margin-top: auto;
}

.load-more {
  text-align: center;
  margin: 2px 0 10px;
}

.link {
  border: 0;
  background: transparent;
  color: var(--text-2);
  font-size: 12px;
  cursor: pointer;
  padding: 5px 10px;
  border-radius: 8px;
}
.link:hover {
  color: var(--text);
  background: rgba(0, 0, 0, 0.04);
}
.link:disabled {
  color: var(--text-3);
}

.time-line {
  text-align: center;
  font-size: 11px;
  color: var(--text-3);
  margin: 14px 0 10px;
  user-select: none;
}

.time-line span {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 8px;
  background: var(--surface-2);
  border: 1px solid var(--line);
}

.new-line {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 14px 0;
  color: var(--text-2);
  font-size: 11px;
  user-select: none;
}
.new-line::before,
.new-line::after {
  content: '';
  flex: 1;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(0, 0, 0, 0.06), transparent);
}
.new-line span {
  flex: none;
}

.sys-line {
  text-align: center;
  font-size: 12px;
  color: var(--text-2);
  margin: 10px 0;
  user-select: none;
}

/* 头像按钮：去掉 button 的默认皮肤，只留一个轻微的抬起 + 发光 */
.avatar-space {
  width: 38px;
  flex: none;
}

.avatar-hit {
  flex: none;
  padding: 0;
  border: 0;
  background: transparent;
  line-height: 0;
  cursor: pointer;
  border-radius: 10px;
  transition: transform 0.14s, box-shadow 0.16s;
}
.avatar-hit:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px -6px rgba(17, 24, 39, 0.12), 0 0 0 2px rgba(140, 240, 200, 0.35);
}
.avatar-hit:active {
  transform: scale(0.96);
}

/* ---------- 资料卡浮层 ---------- */
.pf-mask {
  position: fixed;
  inset: 0;
  z-index: 70;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(8, 12, 20, 0.5);
}

.pf-box {
  position: relative;
  width: 320px;
  max-width: 100%;
  max-height: 90vh;
  overflow-y: auto;
  border-radius: 20px;
}

.pf-close {
  position: absolute;
  top: 10px;
  right: 12px;
  z-index: 2;
  width: 28px;
  height: 28px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 10px;
  background: rgba(20, 26, 38, 0.5);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.16s, color 0.16s;
}
.pf-close:hover {
  background: rgba(0, 0, 0, 0.08);
  color: var(--text);
}

.pf-enter-active,
.pf-leave-active {
  transition: opacity 0.18s ease;
}
.pf-enter-active .pf-box,
.pf-leave-active .pf-box {
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1);
}
.pf-enter-from,
.pf-leave-to {
  opacity: 0;
}
.pf-enter-from .pf-box,
.pf-leave-to .pf-box {
  transform: translateY(12px) scale(0.96);
}

.row {
  display: flex;
  gap: 8px;
  margin-bottom: 3px;
  align-items: flex-start;
  animation: msg-in 0.18s ease-out;
}

@keyframes msg-in {
  from {
    opacity: 0;
    transform: translateY(5px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .row {
    animation: none;
  }
}

.row.mine {
  flex-direction: row-reverse;
}

.wrap {
  position: relative;
  max-width: 62%;
  display: flex;
  align-items: center;
  gap: 7px;
}

.row.mine .wrap {
  flex-direction: row-reverse;
}

/* ---------- 气泡：玻璃 ---------- */
.bubble {
  position: relative;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  user-select: none;
  -webkit-user-select: none;
  -webkit-touch-callout: none;
  cursor: default;
  transition: transform 0.12s;

  /* 对方：比面板深一档的纸色，靠色差区分，不描边 */
  background: var(--surface-3);
  color: var(--text);
}

/* 自己：赤陶实底 —— 整屏唯一的重色块，其余全部安静 */
.row.mine .bubble {
  background: var(--accent);
  color: #fdfaf6;
}

/* 图片和贴图：气泡壳子完全退掉，只剩内容本身。
   必须带上 .row.mine 才压得住自己的赤陶底色 */
.row .bubble.img-bubble,
.row.mine .bubble.img-bubble {
  padding: 0;
  background: transparent;
  overflow: hidden;
  box-shadow: none;
}

.bubble-img {
  display: block;
  max-width: 200px;
  max-height: 200px;
  border-radius: 12px;
  object-fit: cover;
  cursor: zoom-in;
}

.file-input {
  display: none;
}

/* ---------- 录音条：录音时整块输入卡换成它 ---------- */
.rec-field {
  border-color: var(--accent);
  background: var(--surface);
  align-items: center;
  gap: 8px;
  padding: 6px 6px 6px 14px;
}

.rec-dot {
  flex: none;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--danger);
  animation: rec-blink 1s steps(2) infinite;
}

@keyframes rec-blink {
  50% {
    opacity: 0.2;
  }
}

.rec-sec {
  flex: none;
  font-size: 14px;
  font-variant-numeric: tabular-nums;
  color: var(--text);
}

.rec-hint {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  color: var(--text-3);
}

.rec-cancel {
  flex: none;
  height: 30px;
  padding: 0 10px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.14s;
}

.rec-cancel:hover {
  background: var(--surface-3);
}

/* ---------- 语音气泡 ---------- */
.voice {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 92px;
  cursor: pointer;
}

.v-play {
  font-size: 10px;
  line-height: 1;
  color: var(--text-2);
}

.row.mine .v-play {
  color: rgba(253, 250, 246, 0.88);
}

.v-bars {
  display: flex;
  align-items: center;
  gap: 3px;
}

.v-bars i {
  width: 2px;
  border-radius: 2px;
  background: var(--text-2);
}

.v-bars i:nth-child(1) {
  height: 7px;
}
.v-bars i:nth-child(2) {
  height: 13px;
}
.v-bars i:nth-child(3) {
  height: 9px;
}

.row.mine .v-bars i {
  background: rgba(253, 250, 246, 0.82);
}

.v-sec {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-3);
}

.row.mine .v-sec {
  color: rgba(253, 250, 246, 0.72);
}

/* ---------- 大表情（贴图） ---------- */
.sticker {
  font-size: 72px;
  line-height: 1.1;
  user-select: none;
  -webkit-user-select: none;
}

/* 不用尾巴：QQ 那种做法，方向靠左右位置和底色区分，气泡保持完整圆角 */

.bubble:active {
  transform: scale(0.995);
}

/* 不用尾巴：方向靠左右位置和颜色区分，气泡本身留完整圆角 */

.pending {
  display: flex;
  gap: 2px;
  align-items: center;
  flex: none;
}
.pending i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.11);
  animation: blink 1s infinite;
}
.pending i:nth-child(2) {
  animation-delay: 0.2s;
}
.pending i:nth-child(3) {
  animation-delay: 0.4s;
}
@keyframes blink {
  0%,
  100% {
    opacity: 0.25;
  }
  50% {
    opacity: 1;
  }
}

.fail {
  width: 18px;
  height: 18px;
  flex: none;
  border: 0;
  border-radius: 50%;
  background: var(--danger);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  line-height: 18px;
  text-align: center;
  padding: 0;
  cursor: pointer;
  box-shadow: 0 4px 10px -3px rgba(239, 68, 68, 0.7);
}

.read {
  position: absolute;
  right: 4px;
  bottom: -15px;
  font-size: 11px;
  color: var(--text-2);
  white-space: nowrap;
  user-select: none;
}

.empty {
  margin: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 40px 0;
  color: var(--text-3);
}

.empty svg {
  margin-bottom: 6px;
  opacity: 0.55;
}

.empty p {
  margin: 0;
  font-size: 14px;
  color: var(--text-2);
}

.empty span {
  font-size: 12px;
  color: var(--text-3);
}

/* ---------- 输入区 ---------- */
.composer {
  position: relative;
  flex: none;
  padding: 8px 16px 14px;
}

/* 输入卡片：textarea 和发送键住在同一块表面上，不是两个并排的控件 */
.field {
  display: flex;
  align-items: flex-end;
  gap: 6px;
  padding: 5px;
  border-radius: 14px;
  background: var(--surface-2);
  border: 1px solid var(--line);
  transition: background 0.14s, border-color 0.14s;
}

.field:focus-within {
  background: var(--surface);
  border-color: var(--accent);
}

.input {
  flex: 1;
  min-width: 0;
  min-height: 34px;
  max-height: 108px;
  padding: 7px 6px;
  border: 0;
  background: transparent;
  outline: none;
  resize: none;
  font-size: 14px;
  line-height: 1.45;
  color: var(--text);
  overflow-y: auto;
  transition: border-color 0.16s, background 0.16s;
  box-shadow: inset 0 1px 0 rgba(0, 0, 0, 0.08);
}

.input::placeholder {
  color: var(--text-3);
}


.tool {
  flex: none;
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--text-3);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.14s, color 0.14s;
}

.tool:hover {
  background: var(--surface-3);
  color: var(--text-2);
}

.emoji-mask {
  position: fixed;
  inset: 0;
  z-index: 9;
}

.emoji-panel {
  position: absolute;
  left: 16px;
  bottom: 100%;
  margin-bottom: 4px;
  width: 296px;
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  border-radius: 14px;
  background: var(--surface);
  border: 1px solid var(--line);
  box-shadow: var(--shadow-float);
  z-index: 10;
  transform-origin: bottom left;
  animation: panel-in 0.17s cubic-bezier(0.22, 1, 0.36, 1);
}

@keyframes panel-in {
  from {
    opacity: 0;
    transform: translateY(7px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

/* 两页切换：表情 / 我的 */
.panel-tabs {
  display: flex;
  gap: 4px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--line);
}

.panel-tabs button {
  flex: 1;
  height: 26px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  font-size: 12px;
  color: var(--text-3);
  cursor: pointer;
  transition: background 0.14s, color 0.14s;
}

.panel-tabs button.on {
  background: var(--surface-3);
  color: var(--text);
}

.emoji-grid {
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: 2px;
}

.emoji-grid button {
  aspect-ratio: 1;
  min-width: 0;
  padding: 0;
  border: 0;
  background: transparent;
  border-radius: 7px;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
  overflow: hidden;
  transition: background 0.12s;
}

.emoji-grid button:hover {
  background: var(--surface-3);
}

/* 我的表情：4 列，最后一个是「+」 */
.style-row {
  display: flex;
  gap: 4px;
}

.style-row button {
  flex: 1;
  height: 24px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  font-size: 11px;
  color: var(--text-3);
  cursor: pointer;
  transition: background 0.14s, color 0.14s;
}

.style-row button.on {
  background: var(--surface-3);
  color: var(--text);
}

.sticker-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 4px;
  max-height: 196px;
  overflow-y: auto;
  padding-right: 2px;
}

.sticker-grid button {
  aspect-ratio: 1;
  min-width: 0;
  padding: 2px;
  border: 0;
  background: transparent;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.12s;
}

.sticker-grid button:hover {
  background: var(--surface-3);
}

.sticker-grid img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.mine-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 6px;
  min-height: 66px;
}

.mine-item,
.mine-add {
  aspect-ratio: 1;
  min-width: 0;
  padding: 0;
  border: 0;
  border-radius: 9px;
  background: var(--surface-3);
  cursor: pointer;
  overflow: hidden;
}

.mine-item img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.mine-add {
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed var(--line);
  background: transparent;
  color: var(--text-3);
  font-size: 20px;
  transition: background 0.14s;
}

.mine-add:hover {
  background: var(--surface-3);
}

.mine-empty {
  margin: 0;
  font-size: 11px;
  color: var(--text-3);
  text-align: center;
}

.sticker-img {
  display: block;
  width: 96px;
  height: 96px;
  object-fit: contain;
}

/* 贴图区：跟上面的小表情隔一条线，点击直接发 */
.sticker-row {
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: 2px;
  margin-top: 6px;
  padding-top: 8px;
  border-top: 1px solid var(--line);
}

.sticker-row button {
  aspect-ratio: 1;
  min-width: 0;
  padding: 0;
  border: 0;
  background: transparent;
  border-radius: 7px;
  font-size: 26px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.12s;
}

.sticker-row button:hover {
  background: var(--surface-3);
}

.send {
  flex: none;
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #fff;
  background: var(--accent);
  transition: background 0.14s, transform 0.1s;
}

.send:hover:not(:disabled) {
  background: #a8613f;
}

.send:active:not(:disabled) {
  transform: scale(0.94);
}

.send:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow:
    inset 0 1px 0 rgba(0, 0, 0, 0.11),
    0 12px 24px -8px rgba(154, 85, 57, 0.9);
}

.send:active:not(:disabled) {
  transform: translateY(0) scale(0.96);
}

.send:disabled {
  background: var(--surface-3);
  color: var(--text-3);
  cursor: not-allowed;
}
</style>
