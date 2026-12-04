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
  /** 搜索结果的资料卡：多一个「加好友」按钮 */
  showAdd: { type: Boolean, default: false },
  /** 已经发过申请了，按钮变「已申请」 */
  pending: { type: Boolean, default: false },
  /** 「新的朋友」里点开的：底部换成「拒绝 / 同意」 */
  showAccept: { type: Boolean, default: false },
  /** 这条申请正在处理 */
  handling: { type: Boolean, default: false },
  /** 详情还在拉：地区/时间/签名先显示占位，别闪出「未填写」 */
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['chat', 'remove', 'add', 'accept', 'reject'])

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
        <div v-if="user.isFriend || loading" class="info-row">
          <span class="k">添加时间</span>
          <span class="v" :class="{ dim: !friendSince || loading }">{{ loading ? '加载中…' : friendSince || '—' }}</span>
        </div>
      </div>

      <div class="actions">
        <template v-if="showAccept">
          <button class="btn danger" :disabled="handling" @click="emit('reject', user)">拒绝</button>
          <button class="btn primary" :disabled="handling" @click="emit('accept', user)">
            {{ handling ? '处理中…' : '同意' }}
          </button>
        </template>
        <template v-else>
          <button v-if="showAdd" class="btn primary" :disabled="pending" @click="emit('add', user)">
            {{ pending ? '已申请' : '加好友' }}
          </button>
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
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pcard {
  position: relative;
  width: 100%;
  max-width: 340px;
  border-radius: 20px;
  overflow: hidden;
  isolation: isolate;
  background: var(--surface-2);
  border: 1px solid var(--line-2);
  box-shadow: 0 24px 56px -28px rgba(17, 24, 39, 0.12);
}

.body {
  padding: 34px 26px 24px;
  text-align: center;
}

.big {
  margin: 0 auto;
  box-shadow:
    0 14px 34px -12px rgba(17, 24, 39, 0.12),
    0 0 0 1px rgba(0, 0, 0, 0.08),
    0 0 0 5px rgba(0, 0, 0, 0.04);
  border-radius: 24px;
}

.name {
  margin: 16px 0 0;
  font-size: 22px;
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

.state {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: 12px;
  padding: 3px 11px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--text-3);
  background: rgba(0, 0, 0, 0.055);
  border: 1px solid rgba(0, 0, 0, 0.06);
}

.state.on {
  color: var(--online);
  background: rgba(79, 138, 99, 0.12);
  border-color: rgba(79, 138, 99, 0.28);
}

.dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.11);
}
.state.on .dot {
  background: var(--online);
}

.rel {
  opacity: 0.8;
}

.sign {
  margin: 16px auto 0;
  max-width: 300px;
  font-size: 13px;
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
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.055);
  border: 1px solid rgba(0, 0, 0, 0.08);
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
  background: rgba(0, 0, 0, 0.055);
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
  font-size: 14px;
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

.btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.btn:disabled:active {
  transform: none;
}

.primary {
  background: var(--accent);
  color: #fff;
  font-weight: 500;
}
.primary:hover {
  background: #a8613f;
}

.danger {
  background: rgba(255, 107, 107, 0.16);
  border-color: rgba(255, 107, 107, 0.36);
  color: var(--danger);
}
.danger:hover {
  background: rgba(255, 107, 107, 0.24);
}

/* 嵌在右栏时，别撑太满 */
.dense .body {
  padding: 30px 22px 22px;
}
</style>
