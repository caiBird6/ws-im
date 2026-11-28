<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { searchUsers, sendFriendRequest } from '@/api'
import { useChatStore } from '@/stores/chat'
import { toast } from '@/utils/ui'
import Avatar from '@/components/Avatar.vue'

const router = useRouter()
const chatStore = useChatStore()

const keyword = ref('')
const results = ref([])
const searched = ref(false)
const searching = ref(false)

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

async function doAdd(u) {
  const res = await sendFriendRequest({ toUserId: u.userId, message: '' })
  if (res.code === 0) {
    toast.success('申请已发出，等对方同意')
    u.hasPendingRequest = true
  } else {
    toast.error(res.message || '发送失败')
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
        <div v-for="u in results" :key="u.userId" class="user">
          <Avatar :name="u.nickname" :size="42" :online="!!u.online" show-online />
          <div class="meta">
            <div class="name">{{ u.nickname }}</div>
            <div class="sub">@{{ u.account }} · {{ u.online ? '在线' : '离线' }}</div>
          </div>

          <span v-if="u.isFriend" class="tag">已是好友</span>
          <span v-else-if="u.hasPendingRequest" class="tag">已申请</span>
          <button v-else class="add" @click="doAdd(u)">添加</button>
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
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.08);
  color: var(--text-3);
}
.search:focus-within {
  border-color: rgba(61, 220, 151, 0.4);
}

.search input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 13.5px;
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
  font-size: 13.5px;
  font-weight: 500;
  color: #04231a;
  background: linear-gradient(145deg, #55e6ab, #22c58a);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.5),
    0 8px 18px -8px rgba(61, 220, 151, 0.8);
  cursor: pointer;
}
.go:disabled {
  background: rgba(255, 255, 255, 0.08);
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
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 8px;
  border-radius: 14px;
  transition: background 0.16s;
}
.user:hover {
  background: rgba(255, 255, 255, 0.045);
}

.meta {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 13.5px;
  color: var(--text);
}

.sub {
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--text-3);
}

.add {
  flex: none;
  height: 30px;
  padding: 0 15px;
  border: 1px solid rgba(61, 220, 151, 0.3);
  border-radius: 9px;
  background: rgba(61, 220, 151, 0.13);
  color: #8df0c4;
  font-size: 12.5px;
  cursor: pointer;
  transition: background 0.16s;
}
.add:hover {
  background: rgba(61, 220, 151, 0.22);
}

.tag {
  flex: none;
  font-size: 12px;
  color: var(--text-3);
}

.empty {
  padding: 60px 20px;
  text-align: center;
  font-size: 12.5px;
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
  border-radius: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.28);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.07);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.09);
}

.hint p {
  margin: 0 0 8px;
  font-size: 13px;
  color: var(--text-3);
  line-height: 1.7;
}

.hint .dim {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.26);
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
</style>
