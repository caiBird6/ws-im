<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getUserProfile, searchUsers, sendFriendRequest } from '@/api'
import { useChatStore } from '@/stores/chat'
import { toast } from '@/utils/ui'
import Avatar from '@/components/Avatar.vue'
import UserProfileCard from '@/components/UserProfileCard.vue'

const router = useRouter()
const chatStore = useChatStore()

const keyword = ref('')
const results = ref([])
const searched = ref(false)
const searching = ref(false)

/* ---------- 资料卡 ---------- */

/** 先用列表里那条数据秒开，再拉详情补签名/地区 */
const card = reactive({ open: false, loading: false, user: null })

function openCard(u) {
  card.user = { ...u }
  card.open = true
  card.loading = true
  getUserProfile(u.userId)
    .then((res) => {
      if (res.code !== 0 || !card.user || card.user.userId !== u.userId) return
      const next = { ...card.user }
      for (const [k, v] of Object.entries(res.data || {})) {
        // 后端把 avatar 返回 null 时别冲掉列表里的头像
        if (v !== null && v !== undefined) next[k] = v
      }
      card.user = next
    })
    .catch(() => {
      /* 拦截器已经提示过了 */
    })
    .finally(() => {
      card.loading = false
    })
}

function closeCard() {
  card.open = false
  card.user = null
}

/* ---------- 申请留言 ---------- */

const note = reactive({ open: false, sending: false, target: null, message: '' })

const noteCount = (s) => [...String(s || '')].length

function openNote(u) {
  note.target = u
  note.message = ''
  note.open = true
}

function closeNote() {
  if (note.sending) return
  note.open = false
  note.target = null
}

/** 列表那行和资料卡里的按钮，一起改成「已申请」 */
function markPending(userId) {
  results.value.forEach((x) => {
    if (x.userId === userId) x.hasPendingRequest = true
  })
  if (card.user && card.user.userId === userId) {
    card.user = { ...card.user, hasPendingRequest: true }
  }
}

async function sendNote() {
  const u = note.target
  if (!u) return
  note.sending = true
  try {
    const res = await sendFriendRequest({ toUserId: u.userId, message: note.message.trim() })
    if (res.code === 0) {
      toast.success('申请已发出，等对方同意')
      markPending(u.userId)
      note.open = false
      note.target = null
    } else {
      toast.error(res.message || '发送失败')
    }
  } catch (e) {
    /* 拦截器已经提示过了 */
  } finally {
    note.sending = false
  }
}

async function doSearch() {
  const kw = keyword.value.trim()
  if (!kw) {
    toast.warning('输入账号或昵称再搜')
    return
  }
  searching.value = true
  try {
    const res = await searchUsers(kw)
    if (res.code === 0) results.value = res.data || []
    searched.value = true
  } finally {
    searching.value = false
  }
}

function back() {
  if (window.history.state?.back) router.back()
  else router.replace('/chats')
}

onMounted(() => {
  if (!chatStore.friends.length) chatStore.loadFriends()
})
</script>

<template>
  <div class="wrap">
    <div class="sheet glass">
      <header class="head">
        <button class="back" @click="back">
          <svg viewBox="0 0 24 24" width="18" height="18">
            <path d="M15 5l-7 7 7 7" stroke="currentColor" stroke-width="1.9" fill="none" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <h1>添加好友</h1>
        <div class="spacer"></div>
      </header>

      <div class="search-row">
        <div class="search">
          <svg viewBox="0 0 24 24" width="15" height="15">
            <circle cx="11" cy="11" r="6.2" stroke="currentColor" stroke-width="1.7" fill="none" />
            <path d="M15.7 15.7L20 20" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
          </svg>
          <input v-model="keyword" type="text" placeholder="账号或昵称" @keyup.enter="doSearch" />
        </div>
        <button class="go" :disabled="searching" @click="doSearch">
          {{ searching ? '搜索中' : '搜索' }}
        </button>
      </div>

      <div class="scroll">
        <div v-for="u in results" :key="u.userId" class="user" @click="openCard(u)">
          <Avatar :name="u.nickname" :src="u.avatar || ''" :size="42" :online="!!u.online" show-online />
          <div class="meta">
            <div class="name">{{ u.nickname }}</div>
            <div class="sub">@{{ u.account }} · {{ u.online ? '在线' : '离线' }}</div>
          </div>

          <span v-if="u.isFriend" class="tag">已是好友</span>
          <span v-else-if="u.hasPendingRequest" class="tag">已申请</span>
          <button v-else class="add" @click.stop="openNote(u)">添加</button>
        </div>

        <div v-if="searched && !results.length" class="empty">没搜到这个人，换个账号试试</div>

        <div v-if="!searched" class="hint">
          <div class="hint-icon">
            <svg viewBox="0 0 24 24" width="30" height="30">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="1.2" />
              <path d="M16 16l4.5 4.5" stroke="currentColor" stroke-width="1.2" stroke-linecap="round" />
            </svg>
          </div>
          <p>输入对方的账号或昵称</p>
          <p class="dim">搜到之后发个申请，对方同意就能聊天了</p>
        </div>
      </div>
    </div>

    <!-- 资料卡：先看资料，再决定加不加 -->
    <Teleport to="body">
      <transition name="pf">
        <div v-if="card.open" class="pf-mask" @click.self="closeCard">
          <div class="pf-box">
            <button class="pf-close" title="关闭" @click="closeCard">
              <svg viewBox="0 0 24 24" width="15" height="15">
                <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" />
              </svg>
            </button>
            <UserProfileCard
              :user="card.user"
              :loading="card.loading"
              hide-chat
              :show-remove="false"
              show-add
              :pending="!!card.user?.hasPendingRequest"
              @add="openNote"
            />
          </div>
        </div>
      </transition>
    </Teleport>

    <!-- 申请留言：填一句「我是谁」，空着也能发 -->
    <Teleport to="body">
      <transition name="pf">
        <div v-if="note.open" class="note-mask" @click.self="closeNote">
          <div class="note-panel">
            <header class="note-head">
              <h3>发送好友申请</h3>
              <button class="note-close" title="关闭" @click="closeNote">
                <svg viewBox="0 0 24 24" width="15" height="15">
                  <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" />
                </svg>
              </button>
            </header>

            <div class="note-body">
              <div class="note-target">
                <Avatar :name="note.target?.nickname" :src="note.target?.avatar || ''" :size="40" :radius="0.32" />
                <div class="nt-meta">
                  <div class="nt-name">{{ note.target?.nickname }}</div>
                  <div class="nt-account">@{{ note.target?.account }}</div>
                </div>
              </div>

              <label class="note-field">
                <span class="nf-k">验证消息<em>{{ noteCount(note.message) }}/50</em></span>
                <textarea
                  v-model="note.message"
                  rows="3"
                  maxlength="50"
                  placeholder="我是……（可不填）"
                  @keydown.ctrl.enter="sendNote"
                ></textarea>
              </label>
            </div>

            <footer class="note-foot">
              <button class="nf-cancel" @click="closeNote">取消</button>
              <button class="nf-send" :disabled="note.sending" @click="sendNote">
                {{ note.sending ? '发送中…' : '发送' }}
              </button>
            </footer>
          </div>
        </div>
      </transition>
    </Teleport>
  </div>
</template>

<style scoped>
.wrap {
  height: 100%;
  display: flex;
  justify-content: center;
}

.sheet {
  width: 100%;
  max-width: 560px;
  display: flex;
  flex-direction: column;
  border-radius: 20px;
  min-height: 0;
  overflow: hidden;
  background: var(--surface);
}

.head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 18px 12px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
}

.head h1 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
  letter-spacing: 0.3px;
}

.back {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.04);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.back:hover {
  background: rgba(0, 0, 0, 0.055);
  color: var(--text);
}

.spacer {
  flex: 1;
}

.search-row {
  flex: none;
  display: flex;
  gap: 9px;
  padding: 14px 18px;
}

.search {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 7px;
  height: 38px;
  padding: 0 12px;
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.04);
  border: 1px solid rgba(0, 0, 0, 0.055);
  color: var(--text-3);
}
.search:focus-within {
  border-color: rgba(154, 85, 57, 0.4);
}

.search input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--text);
}
.search input::placeholder {
  color: var(--text-3);
}

.go {
  flex: none;
  height: 38px;
  padding: 0 18px;
  border: 0;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 500;
  color: #fff;
  background: var(--accent);
  box-shadow:
    inset 0 1px 0 rgba(0, 0, 0, 0.11),
    0 8px 18px -8px rgba(154, 85, 57, 0.8);
  cursor: pointer;
}
.go:disabled {
  background: rgba(0, 0, 0, 0.055);
  color: var(--text-3);
  box-shadow: none;
}

.scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 12px 16px;
}

.user {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 8px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.16s;
}
.user:hover {
  background: rgba(0, 0, 0, 0.035);
}

.meta {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 14px;
  color: var(--text);
}

.sub {
  margin-top: 3px;
  font-size: 12px;
  color: var(--text-3);
}

.add {
  flex: none;
  height: 30px;
  padding: 0 15px;
  border: 1px solid rgba(154, 85, 57, 0.3);
  border-radius: 10px;
  background: rgba(154, 85, 57, 0.13);
  color: var(--accent);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.16s;
}
.add:hover {
  background: rgba(154, 85, 57, 0.22);
}

.tag {
  flex: none;
  font-size: 12px;
  color: var(--text-3);
}

.empty {
  padding: 60px 20px;
  text-align: center;
  font-size: 13px;
  color: var(--text-3);
}

.hint {
  padding: 72px 20px;
  text-align: center;
}

.hint-icon {
  width: 68px;
  height: 68px;
  margin: 0 auto 18px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-3);
  background: rgba(0, 0, 0, 0.04);
  border: 1px solid rgba(0, 0, 0, 0.04);
  box-shadow: inset 0 1px 0 rgba(0, 0, 0, 0.055);
}

.hint p {
  margin: 0 0 8px;
  font-size: 13px;
  color: var(--text-3);
  line-height: 1.7;
}

.hint .dim {
  font-size: 12px;
  color: var(--text-3);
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
  top: 12px;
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
  background: rgba(0, 0, 0, 0.11);
  color: var(--text);
}

.pf-enter-active,
.pf-leave-active {
  transition: opacity 0.18s ease;
}
.pf-enter-active .pf-box,
.pf-leave-active .pf-box,
.pf-enter-active .note-panel,
.pf-leave-active .note-panel {
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1);
}
.pf-enter-from,
.pf-leave-to {
  opacity: 0;
}
.pf-enter-from .pf-box,
.pf-leave-to .pf-box,
.pf-enter-from .note-panel,
.pf-leave-to .note-panel {
  transform: translateY(12px) scale(0.96);
}

/* ---------- 申请留言浮层（盖在资料卡上面） ---------- */
.note-mask {
  position: fixed;
  inset: 0;
  z-index: 80;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(8, 12, 20, 0.55);
}

.note-panel {
  width: 380px;
  max-width: 100%;
  border-radius: 20px;
  overflow: hidden;
  background: var(--surface);
  border: 1px solid rgba(0, 0, 0, 0.15);
  box-shadow:
    0 30px 70px -24px rgba(17, 24, 39, 0.12),
    inset 0 1px 0 rgba(0, 0, 0, 0.22);
}

.note-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px 10px;
}

.note-head h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}

.note-close {
  width: 28px;
  height: 28px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.055);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.16s, color 0.16s;
}
.note-close:hover {
  background: rgba(0, 0, 0, 0.08);
  color: var(--text);
}

.note-body {
  padding: 4px 20px 6px;
}

/* 「你要加的是谁」—— 免得申请发错人 */
.note-target {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  margin-bottom: 14px;
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.055);
  border: 1px solid rgba(0, 0, 0, 0.08);
}

.nt-meta {
  min-width: 0;
}

.nt-name {
  font-size: 14px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.nt-account {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-3);
}

.note-field {
  display: block;
}

.nf-k {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 7px;
  font-size: 13px;
  color: var(--text-2);
}

.nf-k em {
  font-style: normal;
  font-size: 11px;
  color: var(--text-3);
}

.note-field textarea {
  width: 100%;
  padding: 10px 13px;
  border-radius: 10px;
  border: 1px solid rgba(0, 0, 0, 0.11);
  background: rgba(0, 0, 0, 0.08);
  color: var(--text);
  font-family: inherit;
  font-size: 14px;
  line-height: 1.6;
  outline: none;
  resize: none;
  transition: border-color 0.16s, background 0.16s, box-shadow 0.16s;
}

.note-field textarea::placeholder {
  color: var(--text-3);
}

.note-field textarea:focus {
  border-color: rgba(154, 85, 57, 0.5);
  background: rgba(0, 0, 0, 0.08);
  box-shadow: 0 0 0 3px rgba(154, 85, 57, 0.12);
}

.note-foot {
  display: flex;
  gap: 10px;
  padding: 12px 20px 18px;
}

.nf-cancel,
.nf-send {
  flex: 1;
  height: 40px;
  border-radius: 12px;
  font-size: 14px;
  cursor: pointer;
  border: 1px solid transparent;
}

.nf-cancel {
  background: rgba(0, 0, 0, 0.06);
  border-color: rgba(0, 0, 0, 0.08);
  color: var(--text-2);
}
.nf-cancel:hover {
  background: rgba(0, 0, 0, 0.08);
}

.nf-send {
  background: var(--accent);
  color: #fff;
  font-weight: 600;
  box-shadow:
    inset 0 1px 0 rgba(0, 0, 0, 0.11),
    0 10px 24px -10px rgba(154, 85, 57, 0.8);
}
.nf-send:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

@media (max-width: 900px) {
  .sheet {
    max-width: none;
    border-radius: 20px;
  }
  .search-row {
    padding: 12px;
  }
}

/* 列表分隔线 */
.user + .user::before {
  content: '';
  position: absolute;
  top: 0;
  left: 61px;
  right: 8px;
  height: 1px;
  background: var(--line);
}
</style>
