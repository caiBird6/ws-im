<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useChatStore } from '@/stores/chat'
import { useUserStore } from '@/stores/user'
import { confirm, toast } from '@/utils/ui'
import { compressImage } from '@/utils/image'
import { USE_MOCK } from '@/api'
import Avatar from '@/components/Avatar.vue'

const router = useRouter()
const chatStore = useChatStore()
const userStore = useUserStore()

const fileRef = ref(null)

const name = computed(() => userStore.profile?.nickname || '未登录')
const account = computed(() => userStore.profile?.account || '-')
const userId = computed(() => userStore.profile?.userId ?? '-')
const myRegion = computed(() => userStore.profile?.region || '')
const mySign = computed(() => userStore.profile?.signature || '')
const myAvatar = computed(() => userStore.profile?.avatar || '')

const wsText = computed(() => {
  const map = {
    connected: '已连接',
    connecting: '连接中',
    closed: '已断开，正在重连',
    error: '连接异常',
    mock: 'Mock 模式（未连后端）',
    idle: '未连接'
  }
  return map[chatStore.wsStatus] || '未连接'
})

const wsOn = computed(() => chatStore.wsStatus === 'connected' || chatStore.wsStatus === 'mock')

/* ---------- 头像上传 ---------- */

function pickAvatar() {
  fileRef.value?.click()
}

async function onPickAvatar(e) {
  const file = e.target.files?.[0]
  // 清空 value，否则连续选同一张图不会再触发 change
  e.target.value = ''
  if (!file) return

  if (file.size > 8 * 1024 * 1024) {
    toast.warning('图片太大了，换一张小于 8MB 的')
    return
  }

  try {
    const dataUrl = await compressImage(file, 256)
    userStore.setAvatar(dataUrl)
    toast.success('头像已更新')
  } catch (err) {
    toast.error(err.message || '图片处理失败')
  }
}

function removeAvatar() {
  if (!myAvatar.value) return
  userStore.clearAvatar()
  toast.success('已恢复默认头像')
}

/* ---------- 编辑资料 ---------- */

const editing = reactive({
  open: false,
  saving: false,
  nickname: '',
  region: '',
  signature: ''
})

const charCount = (s) => [...String(s || '')].length

function openEdit() {
  const p = userStore.profile || {}
  editing.nickname = p.nickname || ''
  editing.region = p.region || ''
  editing.signature = p.signature || ''
  editing.open = true
}

function closeEdit() {
  if (editing.saving) return
  editing.open = false
}

async function saveProfile() {
  const nickname = editing.nickname.trim()
  if (!nickname) {
    toast.warning('昵称不能为空')
    return
  }
  if (charCount(nickname) > 16) {
    toast.warning('昵称最多 16 个字')
    return
  }
  if (charCount(editing.signature) > 60) {
    toast.warning('签名最多 60 个字')
    return
  }
  if (charCount(editing.region) > 30) {
    toast.warning('地区最多 30 个字')
    return
  }

  editing.saving = true
  try {
    await userStore.updateProfile({
      nickname,
      region: editing.region,
      signature: editing.signature
    })
    toast.success('资料已保存')
    editing.open = false
  } catch (err) {
    toast.error(err.message || '保存失败')
  } finally {
    editing.saving = false
  }
}

async function onLogout() {
  try {
    await confirm('退出后需要重新登录，会话记录会保留在服务器。', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await userStore.logout()
  chatStore.reset()
  router.replace('/login')
}

onMounted(async () => {
  try {
    // 每次都拉一次：登录接口不带 region / signature，靠这里补全
    await userStore.fetchMe()
    if (!chatStore.friends.length && !chatStore.conversations.length) {
      await chatStore.init()
    }
  } catch (e) {
    /* 离线也能看这个页面 */
  }
})
</script>

<template>
  <div class="mine">
    <div class="sheet glass">
      <header class="head">
        <h1>我的</h1>
      </header>

      <div class="scroll">
        <!-- 个人信息 -->
        <div class="profile">
          <button class="avatar-btn" title="点击更换头像" @click="pickAvatar">
            <Avatar :name="name" :size="84" :radius="0.34" :src="myAvatar" />
            <span class="cam">
              <svg viewBox="0 0 24 24" width="13" height="13">
                <path
                  d="M4 8h3l1.4-2h7.2L17 8h3a1.5 1.5 0 0 1 1.5 1.5v8A1.5 1.5 0 0 1 20 19H4a1.5 1.5 0 0 1-1.5-1.5v-8A1.5 1.5 0 0 1 4 8z"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="1.6"
                  stroke-linejoin="round"
                />
                <circle cx="12" cy="13" r="3.2" fill="none" stroke="currentColor" stroke-width="1.6" />
              </svg>
            </span>
          </button>

          <div class="p-name">{{ name }}</div>
          <div class="p-sub">@{{ account }} · ID {{ userId }}</div>

          <p class="p-sign" :class="{ muted: !mySign }">
            {{ mySign || '还没有个性签名' }}
          </p>

          <div class="p-tags">
            <span class="p-tag" :class="{ muted: !myRegion }">
              <svg viewBox="0 0 24 24" width="11" height="11">
                <path d="M12 21s6.5-5.6 6.5-10.5A6.5 6.5 0 0 0 5.5 10.5C5.5 15.4 12 21 12 21z" fill="none" stroke="currentColor" stroke-width="1.8" />
                <circle cx="12" cy="10.3" r="2.3" fill="none" stroke="currentColor" stroke-width="1.8" />
              </svg>
              {{ myRegion || '地区未填写' }}
            </span>
          </div>

          <div class="p-btns">
            <button class="edit-btn" @click="openEdit">
              <svg viewBox="0 0 24 24" width="14" height="14">
                <path d="M4 20h4l10-10-4-4L4 16v4z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                <path d="M13.5 6.5l4 4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
              </svg>
              编辑资料
            </button>
            <button v-if="myAvatar" class="reset-avatar" @click="removeAvatar">恢复默认头像</button>
          </div>

          <input ref="fileRef" type="file" accept="image/*" class="file" @change="onPickAvatar" />
        </div>

        <!-- 状态 -->
        <div class="group">
          <div class="row">
            <span class="label">连接状态</span>
            <span class="value">
              <i class="dot" :class="{ on: wsOn }"></i>{{ wsText }}
            </span>
          </div>
          <div class="row">
            <span class="label">未读消息</span>
            <span class="value">{{ chatStore.totalUnread }} 条</span>
          </div>
          <div class="row">
            <span class="label">好友</span>
            <span class="value">{{ chatStore.friends.length }} 人</span>
          </div>
        </div>

        <!-- 关于 -->
        <div class="group">
          <div class="row">
            <span class="label">项目</span>
            <span class="value">ws-im · 单体私聊</span>
          </div>
          <div class="row">
            <span class="label">技术栈</span>
            <span class="value">Spring Boot 3 + 原生 WebSocket</span>
          </div>
          <div class="row">
            <span class="label">版本</span>
            <span class="value">v1.0.0</span>
          </div>
        </div>

        <div v-if="USE_MOCK" class="mock-tip">
          当前跑在 Mock 模式，数据都在浏览器内存里，刷新就还原。
        </div>

        <button class="logout" @click="onLogout">退出登录</button>
      </div>
    </div>

    <!-- 编辑资料：挂到 body，避免被 .sheet 的 overflow 裁掉 -->
    <Teleport to="body">
      <transition name="pf">
        <div v-if="editing.open" class="emask" @click.self="closeEdit">
          <div class="epanel">
            <header class="ehead">
              <h3>编辑资料</h3>
              <button class="eclose" title="关闭" @click="closeEdit">
                <svg viewBox="0 0 24 24" width="15" height="15">
                  <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" />
                </svg>
              </button>
            </header>

            <div class="ebody">
              <div class="eavatar">
                <Avatar :name="editing.nickname || name" :src="myAvatar" :size="58" :radius="0.34" />
                <div class="eavatar-side">
                  <div class="eavatar-btns">
                    <button class="elink" @click="pickAvatar">更换头像</button>
                    <button v-if="myAvatar" class="elink danger" @click="removeAvatar">恢复默认</button>
                  </div>
                  <p class="etip">头像暂存在本地，等后端有上传接口后会自动同步给对方</p>
                </div>
              </div>

              <label class="efield">
                <span class="ek">昵称<em>{{ charCount(editing.nickname) }}/16</em></span>
                <input v-model="editing.nickname" type="text" maxlength="16" placeholder="1-16 个字" />
              </label>

              <label class="efield">
                <span class="ek">地区<em>{{ charCount(editing.region) }}/30</em></span>
                <input v-model="editing.region" type="text" maxlength="30" placeholder="比如：浙江 杭州" />
              </label>

              <label class="efield">
                <span class="ek">个性签名<em>{{ charCount(editing.signature) }}/60</em></span>
                <textarea
                  v-model="editing.signature"
                  rows="3"
                  maxlength="60"
                  placeholder="一句话介绍自己"
                ></textarea>
              </label>
            </div>

            <footer class="efoot">
              <button class="ecancel" @click="closeEdit">取消</button>
              <button class="esave" :disabled="editing.saving" @click="saveProfile">
                {{ editing.saving ? '保存中…' : '保存' }}
              </button>
            </footer>
          </div>
        </div>
      </transition>
    </Teleport>
  </div>
</template>

<style scoped>
.mine {
  height: 100%;
  display: flex;
  justify-content: center;
}

.sheet {
  width: 100%;
  max-width: 660px;
  display: flex;
  flex-direction: column;
  border-radius: 24px;
  min-height: 0;
  overflow: hidden;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.2), rgba(255, 255, 255, 0.11));
}

.head {
  flex: none;
  padding: 20px 24px 14px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.head h1 {
  margin: 0;
  font-size: 19px;
  font-weight: 600;
  letter-spacing: 0.3px;
  color: var(--text);
}

.scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 26px 24px 28px;
}

/* ---------- 个人信息 ---------- */
.profile {
  text-align: center;
  padding-bottom: 26px;
}

.avatar-btn {
  position: relative;
  display: block;
  margin: 0 auto;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
  border-radius: 30px;
  transition: transform 0.16s;
}

.avatar-btn:hover {
  transform: translateY(-2px);
}

.avatar-btn:active {
  transform: translateY(0) scale(0.98);
}

/* 右下角小相机，告诉用户这里可以点 */
.cam {
  position: absolute;
  right: -4px;
  bottom: -4px;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.9);
  background: rgba(20, 26, 38, 0.9);
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow:
    0 6px 14px -6px rgba(0, 0, 0, 0.9),
    inset 0 1px 0 rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(10px);
}

.avatar-btn:hover .cam {
  color: var(--accent);
  border-color: rgba(52, 211, 156, 0.5);
}

.file {
  display: none;
}

.reset-avatar {
  margin-top: 12px;
  border: 0;
  background: transparent;
  color: var(--text-3);
  font-size: 12px;
  cursor: pointer;
  padding: 4px 8px;
  transition: color 0.16s;
}

.reset-avatar:hover {
  color: var(--text-2);
}

.p-name {
  margin-top: 16px;
  font-size: 22px;
  font-weight: 600;
  color: var(--text);
  letter-spacing: 0.3px;
}

.p-sub {
  margin-top: 7px;
  font-size: 12.5px;
  color: var(--text-3);
  letter-spacing: 0.2px;
}

.p-sign {
  margin: 12px auto 0;
  max-width: 340px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-2);
  word-break: break-word;
}
.p-sign.muted {
  color: var(--text-3);
  font-style: italic;
}

.p-tags {
  margin-top: 10px;
  display: flex;
  justify-content: center;
}

.p-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 11.5px;
  color: var(--text-2);
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.13);
}
.p-tag.muted {
  color: var(--text-3);
}

.p-btns {
  margin-top: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  flex-wrap: wrap;
}

.edit-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 16px;
  border-radius: 11px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  background: rgba(255, 255, 255, 0.12);
  color: var(--text);
  font-size: 12.5px;
  cursor: pointer;
  transition: background 0.16s, border-color 0.16s, transform 0.14s;
}
.edit-btn:hover {
  background: rgba(255, 255, 255, 0.18);
  border-color: rgba(255, 255, 255, 0.3);
  transform: translateY(-1px);
}
.edit-btn:active {
  transform: scale(0.98);
}

/* ---------- 分组 ---------- */
.group {
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.16);
  overflow: hidden;
  margin-bottom: 14px;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.16);
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 50px;
  padding: 0 18px;
  position: relative;
}

.row + .row::before {
  content: '';
  position: absolute;
  top: 0;
  left: 18px;
  right: 0;
  height: 1px;
  background: rgba(255, 255, 255, 0.055);
}

.label {
  font-size: 13.5px;
  color: var(--text-2);
  flex: none;
}

.value {
  font-size: 12.5px;
  color: var(--text-3);
  display: flex;
  align-items: center;
  gap: 6px;
  text-align: right;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
  display: inline-block;
  flex: none;
}
.dot.on {
  background: var(--accent);
  box-shadow: 0 0 7px rgba(61, 220, 151, 0.8);
}

.mock-tip {
  margin-bottom: 14px;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(251, 191, 92, 0.09);
  border: 1px solid rgba(251, 191, 92, 0.2);
  color: #f3c984;
  font-size: 12px;
  line-height: 1.65;
}

.logout {
  width: 100%;
  height: 46px;
  border-radius: 14px;
  border: 1px solid rgba(255, 107, 107, 0.24);
  background: rgba(255, 107, 107, 0.08);
  color: #ff9a9a;
  font-size: 14px;
  cursor: pointer;
  transition: background 0.16s;
}
.logout:hover {
  background: rgba(255, 107, 107, 0.16);
}

/* ---------- 编辑资料浮层 ---------- */
.emask {
  position: fixed;
  inset: 0;
  z-index: 80;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(8, 12, 20, 0.5);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
}

.epanel {
  width: 400px;
  max-width: 100%;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  border-radius: 22px;
  overflow: hidden;
  background: linear-gradient(165deg, rgba(255, 255, 255, 0.24), rgba(255, 255, 255, 0.14));
  backdrop-filter: blur(30px) saturate(180%) brightness(1.2);
  -webkit-backdrop-filter: blur(30px) saturate(180%) brightness(1.2);
  border: 1px solid rgba(255, 255, 255, 0.26);
  box-shadow:
    0 30px 70px -24px rgba(0, 0, 0, 0.7),
    inset 0 1px 0 rgba(255, 255, 255, 0.45);
}

.ehead {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px 12px;
}

.ehead h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}

.eclose {
  width: 28px;
  height: 28px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.08);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.eclose:hover {
  background: rgba(255, 255, 255, 0.16);
  color: var(--text);
}

.ebody {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 20px 8px;
}

.eavatar {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0 18px;
}

.eavatar-side {
  min-width: 0;
}

.eavatar-btns {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.elink {
  height: 30px;
  padding: 0 12px;
  border-radius: 9px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.1);
  color: var(--text);
  font-size: 12px;
  cursor: pointer;
  transition: background 0.16s;
}
.elink:hover {
  background: rgba(255, 255, 255, 0.18);
}
.elink.danger {
  border-color: rgba(255, 107, 107, 0.3);
  color: #ffb8b8;
  background: rgba(255, 107, 107, 0.12);
}

.etip {
  margin: 8px 0 0;
  font-size: 11px;
  line-height: 1.55;
  color: var(--text-3);
}

.efield {
  display: block;
  margin-bottom: 14px;
}

.ek {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 7px;
  font-size: 12.5px;
  color: var(--text-2);
}

.ek em {
  font-style: normal;
  font-size: 11px;
  color: var(--text-3);
}

.efield input,
.efield textarea {
  width: 100%;
  padding: 10px 13px;
  border-radius: 11px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.12);
  outline: none;
  font-size: 13.5px;
  line-height: 1.6;
  color: var(--text);
  resize: none;
  transition: border-color 0.16s, background 0.16s, box-shadow 0.16s;
}
.efield input::placeholder,
.efield textarea::placeholder {
  color: rgba(255, 255, 255, 0.38);
}
.efield input:focus,
.efield textarea:focus {
  border-color: rgba(61, 220, 151, 0.5);
  background: rgba(255, 255, 255, 0.16);
  box-shadow: 0 0 0 3px rgba(61, 220, 151, 0.12);
}

.efoot {
  flex: none;
  display: flex;
  gap: 10px;
  padding: 12px 20px 18px;
}

.ecancel,
.esave {
  flex: 1;
  height: 40px;
  border-radius: 12px;
  font-size: 13.5px;
  cursor: pointer;
  border: 1px solid transparent;
}

.ecancel {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.16);
  color: var(--text-2);
}
.ecancel:hover {
  background: rgba(255, 255, 255, 0.16);
}

.esave {
  background: linear-gradient(145deg, #55e6ab, #22c58a);
  color: #04231a;
  font-weight: 600;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.5),
    0 10px 24px -10px rgba(61, 220, 151, 0.8);
}
.esave:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.pf-enter-active,
.pf-leave-active {
  transition: opacity 0.18s ease;
}
.pf-enter-active .epanel,
.pf-leave-active .epanel {
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1);
}
.pf-enter-from,
.pf-leave-to {
  opacity: 0;
}
.pf-enter-from .epanel,
.pf-leave-to .epanel {
  transform: translateY(12px) scale(0.96);
}

/* ---------- 窄屏 ---------- */
@media (max-width: 900px) {
  .sheet {
    max-width: none;
    border-radius: 20px;
  }
  .scroll {
    padding: 20px 16px 22px;
  }
  .epanel {
    width: 100%;
  }
}
</style>
