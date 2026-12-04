<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getUserProfile, handleRequest, listRequests } from '@/api'
import { useChatStore } from '@/stores/chat'
import { toast } from '@/utils/ui'
import Avatar from '@/components/Avatar.vue'
import UserProfileCard from '@/components/UserProfileCard.vue'

const router = useRouter()
const chatStore = useChatStore()

const loading = ref(false)
const handling = ref(null)

const requests = computed(() => chatStore.requests)

async function refresh() {
  loading.value = true
  try {
    const res = await listRequests()
    if (res.code === 0) chatStore.requests = res.data || []
  } finally {
    loading.value = false
  }
}

async function onHandle(r, action) {
  handling.value = r.id
  try {
    const res = await handleRequest(r.id, action)
    if (res.code !== 0) {
      toast.error(res.message || '处理失败')
      return false
    }
    toast.success(action === 'ACCEPT' ? '已添加为好友' : '已拒绝')
    chatStore.requests = chatStore.requests.filter((x) => x.id !== r.id)
    if (action === 'ACCEPT') await chatStore.loadFriends()
    return true
  } catch (e) {
    /* 拦截器已经弹过提示了 */
    return false
  } finally {
    handling.value = null
  }
}

/* ---------- 资料卡 ---------- */

/** 先用列表里那条数据秒开，再拉详情补签名/地区 */
const card = reactive({ open: false, loading: false, req: null, user: null })

function openCard(r) {
  card.req = r
  card.user = { ...(r.fromUser || {}) }
  card.open = true

  const uid = r.fromUser?.userId
  if (!uid) return

  card.loading = true
  getUserProfile(uid)
    .then((res) => {
      if (res.code !== 0 || !card.user || card.user.userId !== uid) return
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
  card.req = null
  card.user = null
}

/** 卡里点同意/拒绝，走跟列表按钮同一套逻辑 */
async function onCardHandle(action) {
  const r = card.req
  if (!r) return
  const ok = await onHandle(r, action)
  if (ok) closeCard()
}

function back() {
  if (window.history.state?.back) router.back()
  else router.replace('/contacts')
}

onMounted(refresh)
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
        <h1>新的朋友</h1>
        <span v-if="requests.length" class="count">{{ requests.length }}</span>
        <div class="spacer"></div>
      </header>

      <div class="scroll">
        <div v-for="r in requests" :key="r.id" class="req" @click="openCard(r)">
          <Avatar :name="r.fromUser?.nickname" :src="r.fromUser?.avatar || ''" :size="44" />
          <div class="meta">
            <div class="name">{{ r.fromUser?.nickname }}</div>
            <div class="msg">{{ r.message || '请求添加你为好友' }}</div>
          </div>
          <button class="accept" :disabled="handling === r.id" @click.stop="onHandle(r, 'ACCEPT')">
            {{ handling === r.id ? '…' : '同意' }}
          </button>
          <button class="reject" :disabled="handling === r.id" @click.stop="onHandle(r, 'REJECT')">
            拒绝
          </button>
        </div>

        <div v-if="!requests.length && !loading" class="empty">
          <div class="empty-icon">
            <svg viewBox="0 0 24 24" width="30" height="30">
              <circle cx="10" cy="8" r="3.5" fill="none" stroke="currentColor" stroke-width="1.2" />
              <path d="M3.6 19c0-3.3 2.9-5.5 6.4-5.5 1.1 0 2.2.22 3.1.63" fill="none" stroke="currentColor" stroke-width="1.2" stroke-linecap="round" />
              <path d="M18 14v6M15 17h6" stroke="currentColor" stroke-width="1.2" stroke-linecap="round" />
            </svg>
          </div>
          <p>没有新的好友申请</p>
          <button class="ghost" @click="router.replace('/add')">去加好友</button>
        </div>
      </div>
    </div>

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
              show-accept
              :handling="handling !== null && handling === card.req?.id"
              @accept="onCardHandle('ACCEPT')"
              @reject="onCardHandle('REJECT')"
            />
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
  padding: 18px 18px 14px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
}

.head h1 {
  margin: 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--text);
  letter-spacing: 0.4px;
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

.count {
  min-width: 18px;
  height: 18px;
  padding: 0 6px;
  border-radius: 10px;
  background: rgba(154, 85, 57, 0.16);
  border: 1px solid rgba(154, 85, 57, 0.28);
  color: var(--accent);
  font-size: 11px;
  line-height: 16px;
  text-align: center;
}

.spacer {
  flex: 1;
}

.scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 6px 8px 20px;
}

.req {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 8px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.16s;
}
.req:hover {
  background: rgba(0, 0, 0, 0.035);
}
/* 微信式分割线：从昵称起始处起笔，不顶到左边 */
.req + .req::before {
  content: '';
  position: absolute;
  top: 0;
  left: 64px;
  right: 8px;
  height: 1px;
  background: rgba(0, 0, 0, 0.045);
}

.meta {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 0.15px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.accept {
  flex: none;
  min-width: 56px;
  height: 28px;
  padding: 0 14px;
  border: 0;
  border-radius: 8px;
  background: #4a8a5f;
  color: #fdfaf6;
  font-weight: 600;
  transition: background 0.14s;
  font-size: 13px;
  cursor: pointer;
  transition:
    background 0.15s,
    border-color 0.15s;
}
.accept:hover:not(:disabled) {
  background: rgba(154, 85, 57, 0.22);
  border-color: rgba(154, 85, 57, 0.5);
}
.accept:disabled {
  opacity: 0.55;
  cursor: default;
}

.reject {
  flex: none;
  height: 28px;
  padding: 0 10px;
  border: 0;
  background: transparent;
  color: var(--text-3);
  font-size: 12px;
  cursor: pointer;
}
.reject:hover:not(:disabled) {
  color: var(--text-2);
}

.empty {
  padding: 66px 20px;
  text-align: center;
}

.empty-icon {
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

.empty p {
  margin: 0 0 16px;
  font-size: 13px;
  color: var(--text-3);
}

.ghost {
  padding: 8px 18px;
  border: 1px solid rgba(154, 85, 57, 0.32);
  border-radius: 10px;
  background: rgba(154, 85, 57, 0.12);
  color: var(--accent);
  font-size: 13px;
  cursor: pointer;
}
.ghost:hover {
  background: rgba(154, 85, 57, 0.2);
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
  transition:
    background 0.16s,
    color 0.16s;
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

@media (max-width: 900px) {
  .sheet {
    max-width: none;
    border-radius: 20px;
  }
}

/* 列表分隔线 */
.req + .req::before {
  content: '';
  position: absolute;
  top: 0;
  left: 64px;
  right: 8px;
  height: 1px;
  background: var(--line);
}
</style>
