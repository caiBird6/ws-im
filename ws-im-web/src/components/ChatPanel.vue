<script setup>
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import { confirm, toast } from '@/utils/ui'
import { deleteFriend, getUserProfile } from '@/api'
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
const loadingMore = ref(false)

const TIME_GAP_MS = 5 * 60 * 1000
const RECALL_WINDOW_MS = 2 * 60 * 1000
const LONG_PRESS_MS = 420

const peer = computed(() => chatStore.activeConv?.peer || {})
const myName = computed(() => userStore.profile?.nickname || '我')
const myAvatar = computed(() => userStore.profile?.avatar || '')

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
  const list = [{ key: 'copy', label: '复制' }]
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
  if (key === 'copy') await doCopy(m)
  else if (key === 'recall') {
    if (recallLeft(m) <= 0) {
      toast.warning('发送超过 2 分钟，撤不回了')
      return
    }
    await chatStore.recall(m.id)
  } else if (key === 'delete') chatStore.removeLocal(props.convId, m.id)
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
  () => {
    const el = listRef.value
    if (!el) return
    const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 140
    if (nearBottom) scrollToBottom()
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
        <div class="state">
          <i class="dot" :class="peer.online ? 'on' : 'off'"></i>{{ peer.online ? '在线' : '离线' }}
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

      <template v-for="row in messageRows" :key="row.key">
        <div v-if="row.type === 'time'" class="time-line">{{ row.text }}</div>

        <div v-else-if="row.type === 'new'" class="new-line"><span>以下为新消息</span></div>

        <div v-else-if="row.msg.recalled" class="sys-line">
          {{ row.msg.isMine ? '你' : peer.nickname }} 撤回了一条消息
        </div>

        <div v-else class="row" :class="{ mine: row.msg.isMine }">
          <!-- 对方头像可点：看资料卡（自己的头像点了没意义，就不做） -->
          <button
            v-if="!row.msg.isMine"
            class="avatar-hit"
            title="查看资料"
            @click="openProfile"
          >
            <Avatar :name="peer.nickname" :src="peer.avatar" :size="34" :radius="0.34" />
          </button>
          <Avatar
            v-else
            :name="myName"
            :src="myAvatar"
            :size="34"
            :radius="0.34"
          />

          <div class="wrap">
            <div
              class="bubble"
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
              {{ row.msg.content }}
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

      <div v-if="!chatStore.activeMessages.length" class="empty">还没有消息，说点什么吧</div>
    </div>

    <footer class="composer">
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
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.07), transparent);
}

.back {
  width: 30px;
  height: 30px;
  margin-left: -8px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.back:hover {
  background: rgba(255, 255, 255, 0.07);
  color: var(--text);
}

.who {
  min-width: 0;
}

.name {
  font-size: 14.5px;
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
  font-size: 11px;
  color: var(--text-3);
  line-height: 1;
}

.dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
  display: inline-block;
}
.dot.on {
  background: var(--accent);
  box-shadow: 0 0 6px rgba(61, 220, 151, 0.8);
}

.spacer {
  flex: 1;
}

.close {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.05);
  color: var(--text-3);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.16s;
}

.close:hover {
  background: rgba(255, 255, 255, 0.11);
  color: var(--text);
}

/* ---------- 消息区 ---------- */
.msg-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 18px 24px 10px;
  display: flex;
  flex-direction: column;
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
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
  cursor: pointer;
  padding: 5px 10px;
  border-radius: 8px;
}
.link:hover {
  color: var(--text);
  background: rgba(255, 255, 255, 0.06);
}
.link:disabled {
  color: var(--text-3);
}

.time-line {
  text-align: center;
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.55);
  margin: 10px 0 6px;
  user-select: none;
}

.new-line {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 14px 0;
  color: rgba(255, 255, 255, 0.55);
  font-size: 11px;
  user-select: none;
}
.new-line::before,
.new-line::after {
  content: '';
  flex: 1;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.2), transparent);
}
.new-line span {
  flex: none;
}

.sys-line {
  text-align: center;
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.55);
  margin: 10px 0;
  user-select: none;
}

/* 头像按钮：去掉 button 的默认皮肤，只留一个轻微的抬起 + 发光 */
.avatar-hit {
  flex: none;
  padding: 0;
  border: 0;
  background: transparent;
  line-height: 0;
  cursor: pointer;
  border-radius: 11px;
  transition: transform 0.14s, box-shadow 0.16s;
}
.avatar-hit:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px -6px rgba(0, 0, 0, 0.6), 0 0 0 2px rgba(140, 240, 200, 0.35);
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
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
}

.pf-box {
  position: relative;
  width: 320px;
  max-width: 100%;
  max-height: 90vh;
  overflow-y: auto;
  border-radius: 24px;
}

.pf-close {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 2;
  width: 28px;
  height: 28px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 9px;
  background: rgba(20, 26, 38, 0.5);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  backdrop-filter: blur(8px);
  transition: background 0.16s, color 0.16s;
}
.pf-close:hover {
  background: rgba(255, 255, 255, 0.14);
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
  gap: 10px;
  margin-bottom: 13px;
  align-items: flex-start;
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
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  user-select: none;
  -webkit-user-select: none;
  -webkit-touch-callout: none;
  cursor: default;
  transition: transform 0.12s;

  /* 对方：白色玻璃 */
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.24), rgba(255, 255, 255, 0.15));
  backdrop-filter: blur(18px) saturate(180%) brightness(1.15);
  -webkit-backdrop-filter: blur(18px) saturate(180%) brightness(1.15);
  border: 1px solid rgba(255, 255, 255, 0.22);
  color: var(--text);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.3),
    0 8px 20px -12px rgba(0, 0, 0, 0.6);
}

/* 自己：翡翠绿玻璃（半透明，但底色压深一点，白字才立得住） */
.row.mine .bubble {
  background: linear-gradient(145deg, rgba(18, 158, 116, 0.6), rgba(10, 128, 96, 0.5));
  backdrop-filter: blur(20px) saturate(160%) brightness(1.1);
  -webkit-backdrop-filter: blur(20px) saturate(160%) brightness(1.1);
  border: 1px solid rgba(140, 240, 200, 0.4);
  color: #f4fffa;
  font-weight: 500;
  text-shadow: 0 1px 2px rgba(0, 60, 40, 0.35);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.28),
    inset 0 -1px 0 rgba(110, 231, 183, 0.12),
    0 8px 24px -10px rgba(16, 185, 129, 0.4);
}

.bubble:active {
  transform: scale(0.995);
}

/* 尖角 */
.bubble::before {
  content: '';
  position: absolute;
  top: 15px;
  width: 9px;
  height: 9px;
  background: inherit;
  transform: rotate(45deg);
  border-radius: 2px;
}
.row:not(.mine) .bubble::before {
  left: -4px;
  border-left: 1px solid rgba(255, 255, 255, 0.1);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}
.row.mine .bubble::before {
  right: -4px;
  border-right: 1px solid rgba(255, 255, 255, 0.22);
  border-top: 1px solid rgba(255, 255, 255, 0.22);
}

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
  background: rgba(255, 255, 255, 0.4);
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
  background: linear-gradient(180deg, #ff7b7b, #ef4444);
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
  font-size: 10px;
  color: rgba(255, 255, 255, 0.5);
  white-space: nowrap;
  user-select: none;
}

.empty {
  margin: auto;
  font-size: 12.5px;
  color: var(--text-3);
  padding: 30px 0;
}

/* ---------- 输入区 ---------- */
.composer {
  flex: none;
  display: flex;
  align-items: flex-end;
  gap: 9px;
  padding: 12px 20px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  background: linear-gradient(0deg, rgba(255, 255, 255, 0.06), transparent);
}

.input {
  flex: 1;
  min-width: 0;
  min-height: 42px;
  max-height: 108px;
  padding: 11px 14px;
  border-radius: 13px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  background: rgba(255, 255, 255, 0.12);
  outline: none;
  resize: none;
  font-size: 14px;
  line-height: 1.45;
  color: var(--text);
  overflow-y: auto;
  transition: border-color 0.16s, background 0.16s;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.14);
}

.input::placeholder {
  color: var(--text-3);
}

.input:focus {
  border-color: rgba(61, 220, 151, 0.55);
  background: rgba(255, 255, 255, 0.15);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.16),
    0 0 0 3px rgba(61, 220, 151, 0.14);
}

.send {
  flex: none;
  width: 42px;
  height: 42px;
  border: 0;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #04231a;
  background: linear-gradient(145deg, #55e6ab, #22c58a);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.55),
    0 8px 20px -8px rgba(61, 220, 151, 0.8);
  transition: transform 0.14s, box-shadow 0.14s, opacity 0.14s;
}

.send:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.6),
    0 12px 24px -8px rgba(61, 220, 151, 0.9);
}

.send:active:not(:disabled) {
  transform: translateY(0) scale(0.96);
}

.send:disabled {
  background: rgba(255, 255, 255, 0.07);
  color: var(--text-3);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.06);
  cursor: not-allowed;
}
</style>
