<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import Avatar from '@/components/Avatar.vue'
import ChatPanel from '@/components/ChatPanel.vue'

const route = useRoute()
const router = useRouter()
const chatStore = useChatStore()
const userStore = useUserStore()

const keyword = ref('')
const narrow = ref(false)

/** 窄屏（< 900px）时退化成「列表 → 聊天」的单页跳转 */
function checkWidth() {
  narrow.value = window.innerWidth < 900
}

/** 当前要显示哪个会话：只看路由，没选中就是空态（可以主动关掉聊天窗口） */
const activeConvId = computed(() => {
  const p = route.params.id
  return p ? String(p) : ''
})

const inChat = computed(() => !!activeConvId.value)

/** 路由里的会话 id 要同步给 store，否则 activeConv 是 null，聊天头就取不到对方头像和昵称 */
watch(
  activeConvId,
  (id) => {
    if (id) chatStore.openConversation(id).catch(() => {})
  },
  { immediate: true }
)

function formatTime(t) {
  if (!t) return ''
  const d = dayjs(t)
  const now = dayjs()
  if (d.isSame(now, 'day')) return d.format('HH:mm')
  if (d.isSame(now.subtract(1, 'day'), 'day')) return '昨天'
  const diff = now.startOf('day').diff(d.startOf('day'), 'day')
  if (diff > 0 && diff < 7) return '星期' + '日一二三四五六'[d.day()]
  if (d.isSame(now, 'year')) return d.format('M/D')
  return d.format('YY/M/D')
}

const list = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return chatStore.conversations
  return chatStore.conversations.filter(
    (c) => c.peer?.nickname?.includes(kw) || (c.lastMsgPreview || '').includes(kw)
  )
})

function previewOf(c) {
  if (chatStore.drafts[c.id]) return chatStore.drafts[c.id]
  const t = c.lastMsgPreview || ''
  if (!t) return '还没有消息'
  // 后端把图片 URL 当预览发过来了，界面这一侧先翻译成 [图片]
  if (t.startsWith('http://') || t.startsWith('https://') || t.startsWith('/')) return '[图片]'
  return t
}

function open(c) {
  router.push(`/chat/${c.id}`)
}

/* 没有任何会话被选中时，右侧就保持空态 —— 不强行塞一个会话给用户 */
onMounted(async () => {
  checkWidth()
  window.addEventListener('resize', checkWidth)
  try {
    if (!userStore.profile) await userStore.fetchMe()
    if (!chatStore.conversations.length) await chatStore.init()
    // 无论会话列表空不空，都确保 WS 连上（否则实时推送收不到）
    chatStore.connectWs()
  } catch (e) {
    console.warn('[chats] 初始化未完成', e)
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', checkWidth)
})
</script>

<template>
  <div class="chats" :class="{ 'in-chat': inChat }">
    <!-- ========== 左：会话列表 ========== -->
    <aside class="list-panel glass">
      <header class="head">
        <h1>私聊</h1>
        <button class="round" title="发起聊天" @click="router.push('/add')">
          <svg viewBox="0 0 24 24" width="17" height="17">
            <path d="M12 5.5v13M5.5 12h13" stroke="currentColor" stroke-width="1.9" fill="none" stroke-linecap="round" />
          </svg>
        </button>
      </header>

      <div class="search">
        <svg viewBox="0 0 24 24" width="15" height="15">
          <circle cx="11" cy="11" r="6.2" stroke="currentColor" stroke-width="1.7" fill="none" />
          <path d="M15.7 15.7L20 20" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
        </svg>
        <input v-model="keyword" type="text" placeholder="搜索会话" />
        <button v-if="keyword" class="clear" @click="keyword = ''">
          <svg viewBox="0 0 24 24" width="13" height="13">
            <circle cx="12" cy="12" r="9" fill="currentColor" opacity="0.45" />
            <path d="M9.2 9.2l5.6 5.6M14.8 9.2l-5.6 5.6" stroke="#0b1020" stroke-width="1.7" stroke-linecap="round" />
          </svg>
        </button>
      </div>

      <div class="conv-scroll">
        <button
          v-for="(c, i) in list"
          :key="c.id"
          class="conv"
          :style="{ animationDelay: Math.min(i, 8) * 32 + 'ms' }"
          :class="{ on: String(c.id) === activeConvId }"
          @click="open(c)"
        >
          <Avatar :name="c.peer?.nickname" :src="c.peer?.avatar || ''" :size="44" :online="!!c.peer?.online" show-online />

          <div class="meta">
            <div class="line">
              <span class="name">{{ c.peer?.nickname }}</span>
              <span class="time">{{ formatTime(c.lastMsgAt) }}</span>
            </div>
            <div class="line">
              <span class="preview">
                <b v-if="chatStore.drafts[c.id]" class="draft">[草稿]</b>{{ previewOf(c) }}
              </span>
              <span v-if="c.unread" class="unread">{{ c.unread > 99 ? '99+' : c.unread }}</span>
            </div>
          </div>
        </button>

        <div v-if="!list.length" class="empty">
          <svg viewBox="0 0 24 24" width="38" height="38">
            <path
              d="M12 3.8c-4.7 0-8.5 3.2-8.5 7.2 0 2.3 1.2 4.3 3.1 5.6-.2 1.1-.8 2.1-1.7 3 1.6-.1 3-.7 4-1.4 1 .3 2 .4 3.1.4 4.7 0 8.5-3.2 8.5-7.2S16.7 3.8 12 3.8z"
              fill="none"
              stroke="currentColor"
              stroke-width="1.2"
            />
          </svg>
          <p>{{ keyword ? '没搜到相关会话' : '还没有人跟你聊天' }}</p>
          <button v-if="!keyword" class="ghost" @click="router.push('/contacts')">去通讯录找人</button>
        </div>
      </div>
    </aside>

    <!-- ========== 右：聊天 ========== -->
    <section class="chat-panel glass">
      <ChatPanel v-if="inChat" :conv-id="activeConvId" :compact="narrow" />
      <div v-else class="placeholder">
        <div class="ph-icon">
          <svg viewBox="0 0 24 24" width="34" height="34">
            <path
              d="M12 3.8c-4.7 0-8.5 3.2-8.5 7.2 0 2.3 1.2 4.3 3.1 5.6-.2 1.1-.8 2.1-1.7 3 1.6-.1 3-.7 4-1.4 1 .3 2 .4 3.1.4 4.7 0 8.5-3.2 8.5-7.2S16.7 3.8 12 3.8z"
              fill="none"
              stroke="currentColor"
              stroke-width="1.3"
            />
          </svg>
        </div>
        <p>从左边挑一个会话</p>
        <span class="ph-sub">聊天窗口会开在这里</span>
      </div>
    </section>
  </div>
</template>

<style scoped>
.chats {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 16px;
  height: 100%;
  min-height: 0;
}

/* 两块面板：同一层表面，靠投影浮在暖底上 */
.list-panel,
.chat-panel {
  border-radius: 16px;
  min-height: 0;
  overflow: hidden;
  box-shadow: var(--shadow-panel);
}

.list-panel {
  display: flex;
  flex-direction: column;
  background: var(--surface);
}

.chat-panel {
  display: flex;
  flex-direction: column;
  background: var(--surface);
}

/* ---------- 列表头 ---------- */
.head {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 20px 16px 16px;
}

.head h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 500;
  letter-spacing: -0.2px;
  color: var(--text);
}

.round {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.04);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.16s;
}
.round:hover {
  background: rgba(0, 0, 0, 0.08);
  color: var(--text);
  border-color: var(--line-2);
}

/* ---------- 搜索 ---------- */
.search {
  flex: none;
  display: flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  margin: 0 16px 12px;
  padding: 0 12px;
  border-radius: 10px;
  background: var(--surface-2);
  border: 1px solid var(--line);
  color: var(--text-3);
  transition: border-color 0.16s, background 0.16s;
}

.search:focus-within {
  border-color: rgba(154, 85, 57, 0.45);
  background: rgba(0, 0, 0, 0.08);
}

.search input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 13px;
  color: var(--text);
}
.search input::placeholder {
  color: var(--text-3);
}

.clear {
  border: 0;
  background: transparent;
  padding: 0;
  display: flex;
  cursor: pointer;
}

/* ---------- 会话列表 ---------- */
.conv-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 10px 10px;
}

.conv {
  position: relative;
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  margin-bottom: 0;
  border: 0;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  animation: conv-in 0.26s cubic-bezier(0.22, 1, 0.36, 1) backwards;
  cursor: pointer;
  transition: background 0.14s;
}

.conv:hover {
  background: rgba(0, 0, 0, 0.035);
}

@keyframes conv-in {
  from {
    opacity: 0;
    transform: translateY(7px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

/* 会话之间一条细线：从文字起点开始，不顶到最左，也不碰到右边缘 */
.conv + .conv::before {
  content: '';
  position: absolute;
  top: 0;
  left: 72px;
  right: 16px;
  height: 1px;
  background: var(--line);
}

/* 选中：一层极淡的强调色，不做阴影不做边框 */
.conv.on {
  background: rgba(154, 85, 57, 0.13);
}

.meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
}

.name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.time {
  flex: none;
  font-size: 11px;
  color: var(--text-3);
  font-variant-numeric: tabular-nums;
}

.preview {
  font-size: 13px;
  color: var(--text-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.draft {
  color: var(--danger);
  font-weight: 400;
  margin-right: 1px;
}

.unread {
  flex: none;
  min-width: 17px;
  height: 17px;
  padding: 0 5px;
  border-radius: 10px;
  background: #b85c3f;
  color: #fff;
  font-size: 11px;
  line-height: 17px;
  text-align: center;
  font-variant-numeric: tabular-nums;
}

/* ---------- 空态 ---------- */
.empty {
  padding: 60px 20px;
  text-align: center;
  color: var(--text-3);
}

.empty svg {
  opacity: 0.45;
}

.empty p {
  margin: 14px 0 0;
  font-size: 13px;
}

.ghost {
  margin-top: 16px;
  padding: 7px 16px;
  border: 1px solid rgba(154, 85, 57, 0.35);
  border-radius: 10px;
  background: rgba(154, 85, 57, 0.12);
  color: var(--accent);
  font-size: 13px;
  cursor: pointer;
}
.ghost:hover {
  background: rgba(154, 85, 57, 0.2);
}

/* ---------- 右侧空面板 ---------- */
.placeholder {
  margin: auto;
  text-align: center;
  color: var(--text-3);
}

.ph-icon {
  width: 74px;
  height: 74px;
  margin: 0 auto 18px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-2);
  background: rgba(0, 0, 0, 0.055);
  border: 1px solid rgba(0, 0, 0, 0.08);
  box-shadow: inset 0 1px 0 rgba(0, 0, 0, 0.06);
}

.placeholder p {
  margin: 0;
  font-size: 13px;
  color: var(--text-2);
}

.ph-sub {
  display: block;
  margin-top: 7px;
  font-size: 12px;
  color: var(--text-3);
}

/* ---------- 窄屏：退成单栏 ---------- */
@media (max-width: 900px) {
  .chats {
    grid-template-columns: minmax(0, 1fr);
  }

  .chats.in-chat .list-panel {
    display: none;
  }

  .chats:not(.in-chat) .chat-panel {
    display: none;
  }
}
</style>
