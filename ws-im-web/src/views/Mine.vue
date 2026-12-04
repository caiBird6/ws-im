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
/** 上传中：防止连点、顺便给个视觉反馈 */
const uploading = ref(false)

const name = computed(() => userStore.profile?.nickname || '未登录')
const account = computed(() => userStore.profile?.account || '-')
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

  if (!file.type?.startsWith('image/')) {
    toast.warning('请选择图片文件')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    toast.warning('图片太大了，换一张小于 10MB 的')
    return
  }

  uploading.value = true
  try {
    // 512px 对头像足够，压完一般几十 KB，传上去很快
    const blob = await compressImage(file, 512, 0.9, true)
    await userStore.uploadAvatar(blob)
    toast.success('头像已更新')
  } catch (err) {
    toast.error(err.message || '上传失败')
  } finally {
    uploading.value = false
  }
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

/* ---------- 修改密码 ---------- */

const pwd = reactive({
  open: false,
  saving: false,
  oldPassword: '',
  newPassword: '',
  confirm: ''
})

/** 三个密码框各自的「睁眼」状态，互不影响 */
const showOldPwd = ref(false)
const showNewPwd = ref(false)
const showConfirmPwd = ref(false)

function openPwd() {
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirm = ''
  showOldPwd.value = false
  showNewPwd.value = false
  showConfirmPwd.value = false
  pwd.open = true
}

function closePwd() {
  if (pwd.saving) return
  pwd.open = false
}

async function savePwd() {
  if (!pwd.oldPassword) {
    toast.warning('请输入原密码')
    return
  }
  if (pwd.newPassword.length < 6 || pwd.newPassword.length > 32) {
    toast.warning('新密码要 6-32 位')
    return
  }
  if (pwd.newPassword === pwd.oldPassword) {
    toast.warning('新密码不能和原密码一样')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    toast.warning('两次输入的新密码不一致')
    return
  }

  pwd.saving = true
  try {
    await userStore.changePassword({
      oldPassword: pwd.oldPassword,
      newPassword: pwd.newPassword
    })
    pwd.open = false
    toast.success('密码已修改，请重新登录')
    chatStore.reset()
    router.replace('/login')
  } catch (e) {
    // 拦截器弹过提示的（_handled）这里不重复弹；
    // 剩下的是 404 静默、代码报错这类，必须露出来，不然点了跟没点一样
    console.error('[修改密码] 失败', e)
    if (!e?._handled) {
      toast.error(e?.response?.status === 404 ? '后端没这个接口，重启后端试试' : '修改失败，按 F12 看 Console 里的红字')
    }
  } finally {
    pwd.saving = false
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
          <button
            class="avatar-btn"
            :disabled="uploading"
            :title="uploading ? '上传中…' : '点击更换头像'"
            @click="pickAvatar"
          >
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
          <div class="p-sub">@{{ account }}</div>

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

        <!-- 账号安全 -->
        <div class="group">
          <button class="row row-btn" @click="openPwd">
            <span class="label">修改密码</span>
            <span class="value">
              <svg class="chev" viewBox="0 0 24 24" width="14" height="14">
                <path d="M9 5l7 7-7 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </span>
          </button>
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
                  </div>
                  <p class="etip">头像会上传到云端，换设备登录也能看到</p>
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

    <!-- 修改密码：同样挂到 body -->
    <Teleport to="body">
      <transition name="pf">
        <div v-if="pwd.open" class="emask" @click.self="closePwd">
          <div class="epanel">
            <header class="ehead">
              <h3>修改密码</h3>
              <button class="eclose" title="关闭" @click="closePwd">
                <svg viewBox="0 0 24 24" width="15" height="15">
                  <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" />
                </svg>
              </button>
            </header>

            <div class="ebody">
              <label class="efield">
                <span class="ek">原密码</span>
                <div class="pwd-wrap">
                  <input
                    v-model="pwd.oldPassword"
                    :type="showOldPwd ? 'text' : 'password'"
                    placeholder="当前登录用的密码"
                    autocomplete="current-password"
                  />
                  <button
                    type="button"
                    class="eye"
                    :title="showOldPwd ? '隐藏密码' : '显示密码'"
                    :aria-label="showOldPwd ? '隐藏密码' : '显示密码'"
                    @click="showOldPwd = !showOldPwd"
                  >
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                      <circle cx="12" cy="12" r="3" />
                      <path v-if="!showOldPwd" d="M3.5 3.5l17 17" />
                    </svg>
                  </button>
                </div>
              </label>

              <label class="efield">
                <span class="ek">新密码</span>
                <div class="pwd-wrap">
                  <input
                    v-model="pwd.newPassword"
                    :type="showNewPwd ? 'text' : 'password'"
                    placeholder="6-32 位"
                    autocomplete="new-password"
                  />
                  <button
                    type="button"
                    class="eye"
                    :title="showNewPwd ? '隐藏密码' : '显示密码'"
                    :aria-label="showNewPwd ? '隐藏密码' : '显示密码'"
                    @click="showNewPwd = !showNewPwd"
                  >
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                      <circle cx="12" cy="12" r="3" />
                      <path v-if="!showNewPwd" d="M3.5 3.5l17 17" />
                    </svg>
                  </button>
                </div>
              </label>

              <label class="efield">
                <span class="ek">确认新密码</span>
                <div class="pwd-wrap">
                  <input
                    v-model="pwd.confirm"
                    :type="showConfirmPwd ? 'text' : 'password'"
                    placeholder="再输一次"
                    autocomplete="new-password"
                    @keyup.enter="savePwd"
                  />
                  <button
                    type="button"
                    class="eye"
                    :title="showConfirmPwd ? '隐藏密码' : '显示密码'"
                    :aria-label="showConfirmPwd ? '隐藏密码' : '显示密码'"
                    @click="showConfirmPwd = !showConfirmPwd"
                  >
                    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                      <circle cx="12" cy="12" r="3" />
                      <path v-if="!showConfirmPwd" d="M3.5 3.5l17 17" />
                    </svg>
                  </button>
                </div>
              </label>

              <p class="etip">改完要重新登录，其他设备上的登录也会一起失效。</p>
            </div>

            <footer class="efoot">
              <button class="ecancel" @click="closePwd">取消</button>
              <button class="esave" :disabled="pwd.saving" @click="savePwd">
                {{ pwd.saving ? '提交中…' : '确认修改' }}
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
  border-radius: 20px;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  background: var(--surface);
}

.head {
  flex: none;
  position: sticky;
  top: 0;
  z-index: 1;
  padding: 20px 24px 14px;
  background: var(--surface);
  border-bottom: 1px solid var(--line);
}

.head h1 {
  margin: 0;
  font-size: 18px;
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
  border-radius: 24px;
  transition: transform 0.16s;
}

.avatar-btn:hover {
  transform: translateY(-2px);
}

.avatar-btn:active {
  transform: translateY(0) scale(0.98);
}

/* 上传中：变淡 + 鼠标转圈，别让用户以为点没反应 */
.avatar-btn:disabled {
  cursor: progress;
  opacity: 0.55;
}

.avatar-btn:disabled:hover {
  transform: none;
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
  color: #fff;
  background: rgba(38, 32, 25, 0.68);
  border: 1px solid rgba(255, 255, 255, 0.22);
  box-shadow:
    0 6px 14px -6px rgba(17, 24, 39, 0.12),
    inset 0 1px 0 rgba(0, 0, 0, 0.11);
}

.avatar-btn:hover .cam {
  color: var(--accent);
  border-color: rgba(154, 85, 57, 0.5);
}

.file {
  display: none;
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
  font-size: 13px;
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
  font-size: 12px;
  color: var(--text-2);
  background: rgba(0, 0, 0, 0.055);
  border: 1px solid rgba(0, 0, 0, 0.08);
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
  border-radius: 10px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  background: rgba(0, 0, 0, 0.08);
  color: var(--text);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.16s, border-color 0.16s, transform 0.14s;
}
.edit-btn:hover {
  background: rgba(0, 0, 0, 0.11);
  border-color: var(--line-2);
  transform: translateY(-1px);
}
.edit-btn:active {
  transform: scale(0.98);
}

/* ---------- 分组 ---------- */
.group {
  border-radius: 16px;
  background: var(--surface-2);
  border: 1px solid var(--line);
  overflow: hidden;
  margin-bottom: 14px;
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
  right: 18px;
  height: 1px;
  background: var(--line);
}

.label {
  font-size: 14px;
  color: var(--text-2);
  flex: none;
}

.value {
  font-size: 13px;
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
  background: rgba(0, 0, 0, 0.13);
  display: inline-block;
  flex: none;
}
.dot.on {
  background: var(--accent);
}

/* 可点的那一行（修改密码） */
.row-btn {
  width: 100%;
  border: 0;
  background: transparent;
  font: inherit;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s;
}
.row-btn:hover {
  background: rgba(0, 0, 0, 0.04);
}
.row-btn:hover .label {
  color: var(--text);
}
.chev {
  color: var(--text-3);
  transition: color 0.16s, transform 0.16s;
}
.row-btn:hover .chev {
  color: var(--accent);
  transform: translateX(2px);
}

.mock-tip {
  margin-bottom: 14px;
  padding: 12px 16px;
  border-radius: 12px;
  background: rgba(251, 191, 92, 0.09);
  border: 1px solid rgba(251, 191, 92, 0.2);
  color: #8a6414;
  font-size: 12px;
  line-height: 1.65;
}

.logout {
  width: 100%;
  height: 46px;
  border-radius: 12px;
  border: 1px solid rgba(255, 107, 107, 0.24);
  background: rgba(255, 107, 107, 0.08);
  color: var(--danger);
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
}

.epanel {
  width: 400px;
  max-width: 100%;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  border-radius: 20px;
  overflow: hidden;
  background: var(--surface);
  border: 1px solid rgba(0, 0, 0, 0.15);
  box-shadow:
    0 30px 70px -24px rgba(17, 24, 39, 0.12),
    inset 0 1px 0 rgba(0, 0, 0, 0.22);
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
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.055);
  color: var(--text-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.eclose:hover {
  background: rgba(0, 0, 0, 0.08);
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
  border-radius: 10px;
  border: 1px solid rgba(0, 0, 0, 0.11);
  background: rgba(0, 0, 0, 0.06);
  color: var(--text);
  font-size: 12px;
  cursor: pointer;
  transition: background 0.16s;
}
.elink:hover {
  background: rgba(0, 0, 0, 0.11);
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
  font-size: 13px;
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
  border-radius: 10px;
  border: 1px solid rgba(0, 0, 0, 0.11);
  background: rgba(0, 0, 0, 0.08);
  outline: none;
  font-size: 14px;
  line-height: 1.6;
  color: var(--text);
  resize: none;
  transition: border-color 0.16s, background 0.16s, box-shadow 0.16s;
}
.efield input::placeholder,
.efield textarea::placeholder {
  color: var(--text-3);
}
.efield input:focus,
.efield textarea:focus {
  border-color: rgba(154, 85, 57, 0.5);
  background: rgba(0, 0, 0, 0.08);
  box-shadow: 0 0 0 3px rgba(154, 85, 57, 0.12);
}

/* 密码框 + 右边的眼睛 */
.pwd-wrap {
  position: relative;
}
.pwd-wrap input {
  padding-right: 42px;
}
.eye {
  position: absolute;
  right: 5px;
  top: 50%;
  transform: translateY(-50%);
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--text-3);
  cursor: pointer;
  transition: color 0.16s, background 0.16s;
}
.eye:hover {
  color: var(--text);
  background: rgba(0, 0, 0, 0.06);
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
  font-size: 14px;
  cursor: pointer;
  border: 1px solid transparent;
}

.ecancel {
  background: rgba(0, 0, 0, 0.06);
  border-color: rgba(0, 0, 0, 0.08);
  color: var(--text-2);
}
.ecancel:hover {
  background: rgba(0, 0, 0, 0.08);
}

.esave {
  background: var(--accent);
  color: #fff;
  font-weight: 600;
  box-shadow:
    inset 0 1px 0 rgba(0, 0, 0, 0.11),
    0 10px 24px -10px rgba(154, 85, 57, 0.8);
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
