<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { deleteFriend, getUserProfile } from '@/api'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import { confirm, toast } from '@/utils/ui'
import Avatar from '@/components/Avatar.vue'
import UserProfileCard from '@/components/UserProfileCard.vue'

const router = useRouter()
const chatStore = useChatStore()
const userStore = useUserStore()

const loading = ref(false)
const selectedId = ref(null)
const keyword = ref('')
/** 拉到的用户详情（补 signature 等列表接口没带的字段） */
const detail = ref(null)

const friends = computed(() => {
  const kw = keyword.value.trim()
  const list = [...chatStore.friends].sort((a, b) =>
    String(a.nickname).localeCompare(String(b.nickname), 'zh')
  )
  if (!kw) return list
  return list.filter((f) => f.nickname?.includes(kw) || f.account?.includes(kw))
})

const selected = computed(() => {
  const f = friends.value.find((x) => String(x.userId) === String(selectedId.value))
  if (!f) return null
  // 详情里多出来的字段（signature 等）盖在列表数据上
  if (detail.value && String(detail.value.userId) === String(f.userId)) {
    return { ...f, ...detail.value }
  }
  return f
})

const pendingCount = computed(() => chatStore.requests.length)

async function pick(f) {
  selectedId.value = f.userId
  detail.value = null
  try {
    const res = await getUserProfile(f.userId)
    // 用户可能已经点了别人，别把旧结果显示到新选中的人身上
    if (res.code === 0 && res.data && String(selectedId.value) === String(f.userId)) {
      detail.value = res.data
    }
  } catch (e) {
    /* 详情拉不到就只用列表里的字段，不影响看资料 */
  }
}

async function openChat(f) {
  const id = await chatStore.ensureConversation(f.userId)
  if (id) router.push(`/chat/${id}`)
}

async function onDelete(f) {
  try {
    await confirm(`删除后聊天记录不会消失，但你们不再是好友。确定删除「${f.nickname}」吗？`, '删除好友', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  const res = await deleteFriend(f.userId)
  if (res.code === 0) {
    toast.success('已删除')
    selectedId.value = null
    await chatStore.loadFriends()
  }
}

onMounted(async () => {
  loading.value = true
  try {
    if (!userStore.profile) await userStore.fetchMe()
    await Promise.all([chatStore.loadFriends(), chatStore.loadRequests()])
  } catch (e) {
    toast.error('加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="contacts">
    <!-- ========== 左：通讯录 ========== -->
    <aside class="list-panel glass">
      <header class="head">
        <h1>通讯录</h1>
        <button class="round" title="添加好友" @click="router.push('/add')">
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
        <input v-model="keyword" type="text" placeholder="搜索好友" />
      </div>

      <div class="scroll">
        <button class="entry" @click="router.push('/requests')">
          <span class="icon-box amber">
            <svg viewBox="0 0 24 24" width="18" height="18">
              <circle cx="10" cy="8" r="3.5" fill="none" stroke="currentColor" stroke-width="1.8" />
              <path d="M3.6 19c0-3.3 2.9-5.5 6.4-5.5 1.1 0 2.2.22 3.1.63" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
              <path d="M18 14v6M15 17h6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
            </svg>
          </span>
          <span class="entry-name">新的朋友</span>
          <span v-if="pendingCount" class="badge">{{ pendingCount }}</span>
          <svg class="arrow" viewBox="0 0 24 24" width="15" height="15">
            <path d="M9 5l7 7-7 7" stroke="currentColor" stroke-width="1.8" fill="none" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>

        <div class="group-title">好友 · {{ friends.length }}</div>

        <button
          v-for="f in friends"
          :key="f.userId"
          class="friend"
          :class="{ on: String(f.userId) === String(selectedId) }"
          @click="pick(f)"
        >
          <Avatar :name="f.nickname" :src="f.avatar || ''" :size="40" :online="!!f.online" show-online />
          <span class="f-meta">
            <span class="f-name">{{ f.nickname }}</span>
            <span class="f-sub">{{ f.online ? '在线' : '离线' }}</span>
          </span>
        </button>

        <div v-if="!friends.length && !loading" class="empty">
          {{ keyword ? '没找到这个好友' : '通讯录还是空的' }}
        </div>
      </div>
    </aside>

    <!-- ========== 右：资料 ========== -->
    <section class="detail-panel glass">
      <UserProfileCard
        v-if="selected"
        :user="selected"
        dense
        @chat="openChat"
        @remove="onDelete"
      />

      <div v-else class="placeholder">
        <div class="ph-icon">
          <svg viewBox="0 0 24 24" width="34" height="34">
            <circle cx="12" cy="8" r="3.8" fill="none" stroke="currentColor" stroke-width="1.3" />
            <path d="M4.6 19.6c0-3.4 3.3-5.8 7.4-5.8s7.4 2.4 7.4 5.8" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
          </svg>
        </div>
        <p>选一个好友看资料</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.contacts {
  display: grid;
  grid-template-columns: 312px minmax(0, 1fr);
  gap: 14px;
  height: 100%;
  min-height: 0;
}

.list-panel,
.detail-panel {
  border-radius: 24px;
  min-height: 0;
  overflow: hidden;
}

.list-panel {
  display: flex;
  flex-direction: column;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.21), rgba(255, 255, 255, 0.12));
}

.detail-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.14), rgba(255, 255, 255, 0.07));
}

/* ---------- 头 ---------- */
.head {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 20px 12px;
}

.head h1 {
  margin: 0;
  font-size: 19px;
  font-weight: 600;
  letter-spacing: 0.3px;
  color: var(--text);
}

.round {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.06);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.16s;
}
.round:hover {
  background: rgba(255, 255, 255, 0.12);
  color: var(--text);
}

.search {
  flex: none;
  display: flex;
  align-items: center;
  gap: 7px;
  height: 34px;
  margin: 0 14px 10px;
  padding: 0 11px;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.07);
  color: var(--text-3);
}
.search:focus-within {
  border-color: rgba(61, 220, 151, 0.35);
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

/* ---------- 列表 ---------- */
.scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 10px 12px;
}

.entry {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 9px 10px;
  margin-bottom: 8px;
  border: 1px solid rgba(255, 255, 255, 0.07);
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.035);
  cursor: pointer;
  text-align: left;
  transition: background 0.16s;
}
.entry:hover {
  background: rgba(255, 255, 255, 0.08);
}

.icon-box {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex: none;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.4);
}
.icon-box.amber {
  background: linear-gradient(145deg, #fbbf5c, #e0901d);
}

.entry-name {
  flex: 1;
  font-size: 13.5px;
  color: var(--text);
}

.badge {
  min-width: 17px;
  height: 17px;
  padding: 0 5px;
  border-radius: 9px;
  background: linear-gradient(180deg, #ff7b7b, #ef4444);
  color: #fff;
  font-size: 10.5px;
  line-height: 17px;
  text-align: center;
  box-shadow: 0 3px 8px -3px rgba(239, 68, 68, 0.8);
}

.arrow {
  color: var(--text-3);
  flex: none;
}

.group-title {
  padding: 8px 10px 6px;
  font-size: 11px;
  letter-spacing: 0.4px;
  color: var(--text-3);
  text-transform: uppercase;
}

.friend {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 8px 10px;
  margin-bottom: 2px;
  border: 1px solid transparent;
  border-radius: 14px;
  background: transparent;
  cursor: pointer;
  text-align: left;
  transition: background 0.16s, border-color 0.16s;
}

.friend:hover {
  background: rgba(255, 255, 255, 0.05);
}

.friend.on {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.12), rgba(255, 255, 255, 0.06));
  border-color: rgba(255, 255, 255, 0.13);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.22);
}

.f-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.f-name {
  font-size: 13.5px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.f-sub {
  font-size: 11.5px;
  color: var(--text-3);
}

.empty {
  padding: 50px 16px;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-3);
}

/* ---------- 右侧资料卡 ---------- */
/* 资料卡内容在 components/UserProfileCard.vue，这里只留容器和空态 */
.placeholder {
  text-align: center;
  color: var(--text-3);
}

.ph-icon {
  width: 74px;
  height: 74px;
  margin: 0 auto 18px;
  border-radius: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.3);
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.08);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.1);
}

.placeholder p {
  margin: 0;
  font-size: 13px;
}

/* ---------- 窄屏 ---------- */
@media (max-width: 900px) {
  .contacts {
    grid-template-columns: minmax(0, 1fr);
  }
  .detail-panel {
    display: none;
  }
}
</style>
