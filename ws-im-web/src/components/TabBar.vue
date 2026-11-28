<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useChatStore } from '@/stores/chat'

/**
 * 底部悬浮 Dock：私聊 / 通讯录 / 我的。
 * 用液态玻璃做底 —— 半透明白 + 模糊 + 内侧高光环。
 */
const route = useRoute()
const router = useRouter()
const chatStore = useChatStore()

const tabs = [
  { name: 'chats', label: '私聊', path: '/chats' },
  { name: 'contacts', label: '通讯录', path: '/contacts' },
  { name: 'mine', label: '我的', path: '/mine' }
]

const unread = computed(() => chatStore.totalUnread)
const pending = computed(() => chatStore.requests.length)

/** /chat/:id 也算在「私聊」这个模块下面 */
const activeName = computed(() => (route.name === 'chat' ? 'chats' : route.name))

function badgeOf(name) {
  if (name === 'chats' && unread.value) return unread.value > 99 ? '99+' : unread.value
  if (name === 'contacts' && pending.value) return pending.value > 99 ? '99+' : pending.value
  return ''
}

function go(t) {
  if (route.path !== t.path) router.push(t.path)
}
</script>

<template>
  <nav class="dock">
    <button
      v-for="t in tabs"
      :key="t.name"
      class="item"
      :class="{ on: activeName === t.name }"
      @click="go(t)"
    >
      <span class="icon">
        <!-- 私聊：气泡 -->
        <svg v-if="t.name === 'chats'" viewBox="0 0 24 24" width="19" height="19">
          <path
            d="M12 3.8c-4.7 0-8.5 3.2-8.5 7.2 0 2.3 1.2 4.3 3.1 5.6-.2 1.1-.8 2.1-1.7 3 1.6-.1 3-.7 4-1.4 1 .3 2 .4 3.1.4 4.7 0 8.5-3.2 8.5-7.2S16.7 3.8 12 3.8z"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linejoin="round"
          />
        </svg>

        <!-- 通讯录：两个人 -->
        <svg v-else-if="t.name === 'contacts'" viewBox="0 0 24 24" width="19" height="19">
          <circle cx="9" cy="8" r="3.3" fill="none" stroke="currentColor" stroke-width="1.6" />
          <path
            d="M3 19.2c0-3.1 2.7-5.2 6-5.2s6 2.1 6 5.2"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linecap="round"
          />
          <path
            d="M16.2 5.2a3 3 0 0 1 0 5.7M18 13.8c1.8.5 3 2 3 4"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linecap="round"
          />
        </svg>

        <!-- 我的：单人 -->
        <svg v-else viewBox="0 0 24 24" width="19" height="19">
          <circle cx="12" cy="7.9" r="3.8" fill="none" stroke="currentColor" stroke-width="1.6" />
          <path
            d="M4.6 19.8c0-3.5 3.3-6 7.4-6s7.4 2.5 7.4 6"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linecap="round"
          />
        </svg>

        <i v-if="badgeOf(t.name)" class="badge">{{ badgeOf(t.name) }}</i>
      </span>

      <span class="label">{{ t.label }}</span>
    </button>
  </nav>
</template>

<style scoped>
.dock {
  position: fixed;
  left: 50%;
  bottom: 26px;
  transform: translateX(-50%);
  z-index: 40;
  display: flex;
  gap: 4px;
  padding: 6px;
  border-radius: 22px;

  background: rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(30px) saturate(190%);
  -webkit-backdrop-filter: blur(30px) saturate(190%);
  border: 1px solid rgba(255, 255, 255, 0.22);
  box-shadow:
    0 24px 50px -16px rgba(0, 0, 0, 0.7),
    0 2px 6px rgba(0, 0, 0, 0.2),
    inset 0 1px 0 rgba(255, 255, 255, 0.45),
    inset 0 -1px 0 rgba(255, 255, 255, 0.1);
}

.item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 18px;
  border: 0;
  border-radius: 16px;
  background: transparent;
  color: var(--text-2);
  font-size: 13.5px;
  letter-spacing: 0.2px;
  cursor: pointer;
  transition: color 0.18s, background 0.18s, box-shadow 0.18s;
  -webkit-tap-highlight-color: transparent;
}

.item:hover {
  color: rgba(255, 255, 255, 0.85);
  background: rgba(255, 255, 255, 0.05);
}

/* 选中：一块凸起的玻璃胶囊 */
.item.on {
  color: #eafff6;
  background: linear-gradient(
    180deg,
    rgba(255, 255, 255, 0.19),
    rgba(255, 255, 255, 0.085)
  );
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.42),
    inset 0 -1px 0 rgba(255, 255, 255, 0.08),
    0 6px 14px -6px rgba(0, 0, 0, 0.6);
}

.item.on .icon {
  color: var(--accent);
}

.icon {
  position: relative;
  display: flex;
  line-height: 0;
  transition: color 0.18s;
}

.label {
  white-space: nowrap;
}

.badge {
  position: absolute;
  top: -5px;
  right: -7px;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  border-radius: 8px;
  background: linear-gradient(180deg, #ff7b7b, #f04a4a);
  color: #fff;
  font-size: 10px;
  font-style: normal;
  line-height: 15px;
  text-align: center;
  font-weight: 500;
  box-shadow: 0 2px 6px rgba(240, 74, 74, 0.55), 0 0 0 1.5px rgba(10, 14, 22, 0.9);
}

@media (max-width: 520px) {
  .item {
    padding: 0 12px;
    gap: 6px;
    font-size: 12.5px;
  }
}
</style>
