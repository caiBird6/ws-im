<script setup>
import { computed } from 'vue'
import Avatar from './Avatar.vue'

const props = defineProps({
  /** { userId, nickname, account, avatar, online, signature, isFriend } */
  user: { type: Object, default: null },
  /** 嵌在右栏里时收一点尺寸 */
  dense: { type: Boolean, default: false },
  /** 聊天里点头像打开的，不需要「发消息」（本来就在聊） */
  hideChat: { type: Boolean, default: false },
  showRemove: { type: Boolean, default: true },
  /** 详情还在拉：地区/时间/签名先显示占位，别闪出「未填写」 */
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['chat', 'remove'])

const online = computed(() => !!props.user?.online)
const name = computed(() => props.user?.nickname || '未知用户')
const signature = computed(() => (props.user?.signature || '').trim())
const region = computed(() => (props.user?.region || '').trim())
const size = computed(() => (props.dense ? 84 : 96))

/** 「添加时间」只显示到天，聊天软件里显示到秒没意义 */
function fmtSince(v) {
  if (!v) return ''
  const d = new Date(v)
  if (Number.isNaN(d.getTime())) return ''
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
const friendSince = computed(() => fmtSince(props.user?.friendSince))
</script>

<template>
  <div class="pcard" :class="{ dense }" v-if="user">
    <!-- 头像的光晕：把头像放大模糊当背景，像玻璃后面透出来的颜色 -->
    <div class="halo" aria-hidden="true">
      <Avatar :name="name" :src="user.avatar || ''" :size="160" :radius="0.5" />
    </div>

    <div class="body">
      <Avatar
        class="big"
        :name="name"
        :src="user.avatar || ''"
        :size="size"
        :radius="0.34"
        :online="online"
        show-online
      />

      <h2 class="name">{{ name }}</h2>

      <div class="meta">
        <span v-if="user.account" class="account">@{{ user.account }}</span>
        <span v-if="user.userId" class="uid">ID {{ user.userId }}</span>
      </div>

      <div class="state" :class="{ on: online }">
        <i class="dot"></i>
        {{ online ? '在线' : '离线' }}
        <span v-if="user.isFriend" class="rel">· 好友</span>
        <span v-else class="rel">· 非好友</span>
      </div>

      <p v-if="loading" class="sign muted">加载中…</p>
      <p v-else-if="signature" class="sign">{{ signature }}</p>
      <p v-else class="sign muted">这个人很懒，什么也没写</p>

      <div class="info">
        <div class="info-row">
          <span class="k">地区</span>
          <span class="v" :class="{ dim: !region || loading }">{{ loading ? '加载中…' : region || '未填写' }}</span>
        </div>
        <div class="info-row">
          <span class="k">添加时间</span>
          <span class="v" :class="{ dim: !friendSince || loading }">{{ loading ? '加载中…' : friendSince || '还不是好友' }}</span>
        </div>
      </div>

      <div class="actions">
        <button v-if="!hideChat" class="btn primary" @click="emit('chat', user)">
          <svg viewBox="0 0 24 24" width="15" height="15">
            <path
              d="M12 4.2c-4.4 0-8 3-8 6.8 0 2.1 1.1 4 2.9 5.2-.2 1-.7 1.9-1.5 2.7 1.5-.1 2.8-.6 3.7-1.3.9.2 1.9.4 2.9.4 4.4 0 8-3 8-6.8s-3.6-7-8-7z"
              fill="currentColor"
            />
          </svg>
          发消息
        </button>
        <button v-if="showRemove && user.isFriend" class="btn danger" @click="emit('remove', user)">
          删除好友
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pcard {
  position: relative;
  width: 100%;
  max-width: 340px;
  border-radius: 24px;
  overflow: hidden;
  isolation: isolate;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.24), rgba(255, 255, 255, 0.14));
  backdrop-filter: blur(30px) saturate(180%) brightness(1.2);
  -webkit-backdrop-filter: blur(30px) saturate(180%) brightness(1.2);
  border: 1px solid rgba(255, 255, 255, 0.26);
  box-shadow:
    0 30px 70px -24px rgba(0, 0, 0, 0.7),
    inset 0 1px 0 rgba(255, 255, 255, 0.45);
}

/* 顶部一圈彩色晕，让卡片不是死板的方块 */
.halo {
  position: absolute;
  top: -46px;
  left: 50%;
  transform: translateX(-50%);
  filter: blur(46px) saturate(150%);
  opacity: 0.34;
  z-index: -1;
  pointer-events: none;
}

.body {
  padding: 34px 26px 24px;
  text-align: center;
}

.big {
  margin: 0 auto;
  box-shadow:
    0 14px 34px -12px rgba(0, 0, 0, 0.6),
    0 0 0 1px rgba(255, 255, 255, 0.16),
    0 0 0 5px rgba(255, 255, 255, 0.06);
  border-radius: 30px;
}

.name {
  margin: 16px 0 0;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.3px;
  color: var(--text);
  word-break: break-all;
}

.meta {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  margin-top: 7px;
  font-size: 12px;
  color: var(--text-3);
  flex-wrap: wrap;
}

.account {
  letter-spacing: 0.2px;
}

.uid {
  padding: 1px 7px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.state {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: 12px;
  padding: 3px 11px;
  border-radius: 999px;
  font-size: 11.5px;
  color: var(--text-3);
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.state.on {
  color: #9df3cd;
  background: rgba(52, 211, 156, 0.14);
  border-color: rgba(52, 211, 156, 0.32);
}

.dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.4);
}
.state.on .dot {
  background: var(--accent);
  box-shadow: 0 0 6px rgba(61, 220, 151, 0.9);
}

.rel {
  opacity: 0.8;
}

.sign {
  margin: 16px auto 0;
  max-width: 300px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-2);
  word-break: break-word;
}
.sign.muted {
  color: var(--text-3);
  font-style: italic;
}

/* 资料行：地区 / 添加时间，左标签右值 */
.info {
  margin: 18px auto 0;
  max-width: 300px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  overflow: hidden;
  text-align: left;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  min-height: 40px;
  padding: 0 14px;
  position: relative;
}

.info-row + .info-row::before {
  content: '';
  position: absolute;
  top: 0;
  left: 14px;
  right: 0;
  height: 1px;
  background: rgba(255, 255, 255, 0.09);
}

.info-row .k {
  flex: none;
  font-size: 13px;
  color: var(--text-3);
}

.info-row .v {
  font-size: 13px;
  color: var(--text);
  text-align: right;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.info-row .v.dim {
  color: var(--text-3);
}

.actions {
  display: flex;
  gap: 9px;
  margin-top: 22px;
}

.btn {
  flex: 1;
  min-width: 0;
  height: 40px;
  border-radius: 12px;
  font-size: 13.5px;
  white-space: nowrap;
  cursor: pointer;
  border: 1px solid transparent;
  transition: transform 0.14s, background 0.16s, border-color 0.16s;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.btn:active {
  transform: scale(0.98);
}

.primary {
  background: linear-gradient(145deg, #55e6ab, #22c58a);
  color: #04231a;
  font-weight: 600;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.55),
    0 10px 24px -10px rgba(61, 220, 151, 0.8);
}
.primary:hover {
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.6),
    0 14px 28px -10px rgba(61, 220, 151, 0.9);
}

.danger {
  background: rgba(255, 107, 107, 0.16);
  border-color: rgba(255, 107, 107, 0.36);
  color: #ffb8b8;
}
.danger:hover {
  background: rgba(255, 107, 107, 0.24);
}

/* 嵌在右栏时，别撑太满 */
.dense .body {
  padding: 30px 22px 22px;
}
</style>
