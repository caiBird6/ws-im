<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { handleRequest, listRequests } from '@/api'
import { useChatStore } from '@/stores/chat'
import { toast } from '@/utils/ui'
import Avatar from '@/components/Avatar.vue'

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
      return
    }
    toast.success(action === 'ACCEPT' ? '已添加为好友' : '已拒绝')
    chatStore.requests = chatStore.requests.filter((x) => x.id !== r.id)
    if (action === 'ACCEPT') await chatStore.loadFriends()
  } finally {
    handling.value = null
  }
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
        <div v-for="r in requests" :key="r.id" class="req">
          <Avatar :name="r.fromUser?.nickname" :size="42" />
          <div class="meta">
            <div class="name">{{ r.fromUser?.nickname }}</div>
            <div class="msg">{{ r.message || '请求添加你为好友' }}</div>
          </div>
          <button class="accept" :disabled="handling === r.id" @click="onHandle(r, 'ACCEPT')">
            {{ handling === r.id ? '…' : '同意' }}
          </button>
          <button class="reject" :disabled="handling === r.id" @click="onHandle(r, 'REJECT')">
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
  border-radius: 24px;
  min-height: 0;
  overflow: hidden;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.14), rgba(255, 255, 255, 0.06));
}

.head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 18px 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.head h1 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
  letter-spacing: 0.3px;
}

.back {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.back:hover {
  background: rgba(255, 255, 255, 0.11);
  color: var(--text);
}

.count {
  min-width: 18px;
  height: 18px;
  padding: 0 6px;
  border-radius: 9px;
  background: rgba(61, 220, 151, 0.16);
  border: 1px solid rgba(61, 220, 151, 0.28);
  color: #8df0c4;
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
  padding: 10px 12px 16px;
}

.req {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 8px;
  border-radius: 14px;
  transition: background 0.16s;
}
.req:hover {
  background: rgba(255, 255, 255, 0.045);
}

.meta {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 13.5px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg {
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--text-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.accept {
  flex: none;
  height: 30px;
  padding: 0 15px;
  border: 0;
  border-radius: 9px;
  color: #04231a;
  font-size: 12.5px;
  font-weight: 500;
  background: linear-gradient(145deg, #55e6ab, #22c58a);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.45),
    0 6px 14px -6px rgba(61, 220, 151, 0.8);
  cursor: pointer;
}
.accept:disabled {
  opacity: 0.6;
}

.reject {
  flex: none;
  height: 30px;
  padding: 0 9px;
  border: 0;
  background: transparent;
  color: var(--text-3);
  font-size: 12.5px;
  cursor: pointer;
}
.reject:hover {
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
  border-radius: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.28);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.07);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.09);
}

.empty p {
  margin: 0 0 16px;
  font-size: 12.5px;
  color: var(--text-3);
}

.ghost {
  padding: 8px 18px;
  border: 1px solid rgba(61, 220, 151, 0.32);
  border-radius: 10px;
  background: rgba(61, 220, 151, 0.12);
  color: #8df0c4;
  font-size: 12.5px;
  cursor: pointer;
}
.ghost:hover {
  background: rgba(61, 220, 151, 0.2);
}

@media (max-width: 900px) {
  .sheet {
    max-width: none;
    border-radius: 20px;
  }
}
</style>
