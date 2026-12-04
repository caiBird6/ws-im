<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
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

/** 把「最后活跃时间」转成「刚刚 / X分钟前 / X小时前 / 昨天」这种相对说法 */
function lastActiveText(f) {
  if (f.online) return '在线'
  if (!f.lastActiveAt) return '离线'
  const d = dayjs(f.lastActiveAt)
  if (!d.isValid()) return '离线'
  const diffMin = dayjs().diff(d, 'minute')
  if (diffMin < 1) return '刚刚活跃'
  if (diffMin < 60) return `${diffMin}分钟前活跃`
  const diffHour = dayjs().diff(d, 'hour')
  if (diffHour < 24) return `${diffHour}小时前活跃`
  const diffDay = dayjs().diff(d, 'day')
  if (diffDay < 7) return `${diffDay}天前活跃`
  return d.format('M月D日活跃')
}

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

/** 窄屏时资料卡是浮层：点遮罩或右上角 × 关掉（宽屏右栏常驻，不用关） */
function closeCard() {
  if (window.innerWidth > 900) return
  selectedId.value = null
  detail.value = null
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
            <span class="f-sub" :class="f.online ? 'is-online' : 'is-offline'">{{ lastActiveText(f) }}</span>
          </span>
        </button>

        <div v-if="!friends.length && !loading" class="empty">
          {{ keyword ? '没找到这个好友' : '通讯录还是空的' }}
        </div>
      </div>
    </aside>

    <!-- ========== 右：资料 ========== -->
    <section class="detail-panel glass" :class="{ open: !!selected }" @click.self="closeCard">
      <button v-if="selected" class="card-close" title="关闭" @click="closeCard">
        <svg viewBox="0 0 24 24" width="16" height="16">
          <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.9" fill="none" stroke-linecap="round" />
        </svg>
      </button>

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

.detail-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--surface);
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
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 0.3px;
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
}

.search {
  flex: none;
  display: flex;
  align-items: center;
  gap: 7px;
  height: 34px;
  margin: 0 14px 10px;
  padding: 0 11px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.04);
  border: 1px solid rgba(0, 0, 0, 0.04);
  color: var(--text-3);
}
.search:focus-within {
  border-color: rgba(154, 85, 57, 0.35);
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
  border: 1px solid rgba(0, 0, 0, 0.04);
  border-radius: 16px;
  background: rgba(0, 0, 0, 0.03);
  cursor: pointer;
  text-align: left;
  transition: background 0.16s;
}
.entry:hover {
  background: rgba(0, 0, 0, 0.055);
}

.icon-box {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-2);
  background: var(--surface-3);
  flex: none;
}
.icon-box.amber {
  background: var(--surface-3);
}

.entry-name {
  flex: 1;
  font-size: 14px;
  color: var(--text);
}

.badge {
  min-width: 17px;
  height: 17px;
  padding: 0 5px;
  border-radius: 10px;
  background: #b85c3f;
  color: #fff;
  font-size: 11px;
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
  position: relative;
  width: 100%;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 8px 10px;
  margin-bottom: 2px;
  border: 1px solid transparent;
  border-radius: 12px;
  background: transparent;
  cursor: pointer;
  text-align: left;
  transition: background 0.16s, border-color 0.16s;
}

.friend:hover {
  background: rgba(0, 0, 0, 0.04);
}

.friend.on {
  background: var(--surface-3);
  border-color: rgba(0, 0, 0, 0.08);
  box-shadow: inset 0 1px 0 rgba(0, 0, 0, 0.11);
}

.f-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.f-name {
  font-size: 14px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.f-sub {
  font-size: 12px;
  color: var(--text-3);
}

.f-sub.is-online {
  color: var(--online);
  font-weight: 600;
}

.f-sub.is-offline {
  color: var(--text-3);
}

.empty {
  padding: 50px 16px;
  text-align: center;
  font-size: 13px;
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
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-3);
  background: rgba(0, 0, 0, 0.035);
  border: 1px solid rgba(0, 0, 0, 0.055);
  box-shadow: inset 0 1px 0 rgba(0, 0, 0, 0.06);
}

.placeholder p {
  margin: 0;
  font-size: 13px;
}

/* ---------- 窄屏：右栏改成浮层 ---------- */
.card-close {
  display: none;
}

@media (max-width: 900px) {
  .contacts {
    grid-template-columns: minmax(0, 1fr);
  }

  /* 不再并排，资料卡盖在列表之上 */
  .detail-panel {
    position: fixed;
    inset: 0;
    z-index: 80;
    align-items: flex-start;
    padding: 60px 16px 24px;
    border: 0;
    border-radius: 0;
    overflow-y: auto;
    background: rgba(15, 20, 28, 0.32);
    box-shadow: none;
  }

  /* 没选人就不显示，别挡住列表 */
  .detail-panel:not(.open) {
    display: none;
  }

  .card-close {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    position: absolute;
    top: 18px;
    right: 18px;
    width: 34px;
    height: 34px;
    padding: 0;
    border-radius: 10px;
    border: 1px solid rgba(0, 0, 0, 0.08);
    background: rgba(0, 0, 0, 0.06);
    color: var(--text-2);
    cursor: pointer;
  }
  .card-close:hover {
    background: rgba(0, 0, 0, 0.11);
  }
}

/* 列表分隔线 */
.friend + .friend::before {
  content: '';
  position: absolute;
  top: 0;
  left: 61px;
  right: 10px;
  height: 1px;
  background: var(--line);
}
</style>
