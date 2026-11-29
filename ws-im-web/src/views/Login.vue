<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { toast } from '@/utils/ui'
import { USE_MOCK } from '@/api'

const router = useRouter()
const userStore = useUserStore()

const mode = ref('login')
const loading = ref(false)

/** 三个密码框各自的「睁眼」状态，互不影响 */
const showLoginPwd = ref(false)
const showRegPwd = ref(false)
const showRegConfirm = ref(false)

const loginForm = reactive({ account: 'caibird', password: '123456' })
const regForm = reactive({ account: '', nickname: '', password: '', confirm: '' })

async function onLogin() {
  if (!loginForm.account || !loginForm.password) {
    toast.warning('请填写账号和密码')
    return
  }
  loading.value = true
  try {
    await userStore.login({ ...loginForm })
    toast.success('登录成功')
    router.replace('/chats')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  if (!regForm.account || !regForm.nickname || !regForm.password) {
    toast.warning('请把信息填完整')
    return
  }
  if (regForm.password !== regForm.confirm) {
    toast.warning('两次密码不一致')
    return
  }
  loading.value = true
  try {
    await userStore.register({
      account: regForm.account,
      nickname: regForm.nickname,
      password: regForm.password
    })
    toast.success('注册成功，去登录吧')
    loginForm.account = regForm.account
    loginForm.password = regForm.password
    mode.value = 'login'
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <div class="stage">
      <!-- 左：品牌 -->
      <section class="brand">
        <div class="logo">
          <svg viewBox="0 0 24 24" width="26" height="26">
            <path
              d="M12 3.8c-4.7 0-8.5 3.2-8.5 7.2 0 2.3 1.2 4.3 3.1 5.6-.2 1.1-.8 2.1-1.7 3 1.6-.1 3-.7 4-1.4 1 .3 2 .4 3.1.4 4.7 0 8.5-3.2 8.5-7.2S16.7 3.8 12 3.8z"
              fill="currentColor"
            />
          </svg>
        </div>

        <h1>ws<span>·</span>im</h1>
        <p class="slogan">一个跑在 Spring WebSocket 上的私聊</p>

        <ul class="points">
          <li>
            <i></i>
            HTTP 发消息，WebSocket 只负责推
          </li>
          <li>
            <i></i>
            游标分页 · 未读数 · 已读回执
          </li>
          <li>
            <i></i>
            幂等键 · 令牌桶限流 · Trie 敏感词
          </li>
        </ul>
      </section>

      <!-- 右：表单 -->
      <section class="card glass">
        <template v-if="mode === 'login'">
          <h2>欢迎回来</h2>
          <p class="sub">登录后接着聊</p>

          <label class="field">
            <span>账号</span>
            <input v-model="loginForm.account" type="text" placeholder="4-20 位字母数字" autocomplete="username" />
          </label>

          <label class="field">
            <span>密码</span>
            <div class="pwd">
              <input
                v-model="loginForm.password"
                :type="showLoginPwd ? 'text' : 'password'"
                placeholder="6-32 位"
                autocomplete="current-password"
                @keyup.enter="onLogin"
              />
              <button
                type="button"
                class="eye"
                :title="showLoginPwd ? '隐藏密码' : '显示密码'"
                :aria-label="showLoginPwd ? '隐藏密码' : '显示密码'"
                @click="showLoginPwd = !showLoginPwd"
              >
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                  <circle cx="12" cy="12" r="3" />
                  <path v-if="!showLoginPwd" d="M3.5 3.5l17 17" />
                </svg>
              </button>
            </div>
          </label>

          <button class="primary" :disabled="loading" @click="onLogin">
            {{ loading ? '登录中…' : '登录' }}
          </button>

          <button class="switch" @click="mode = 'register'">还没有账号？去注册</button>
        </template>

        <template v-else>
          <h2>创建账号</h2>
          <p class="sub">填完就能加好友聊天</p>

          <label class="field">
            <span>账号</span>
            <input v-model="regForm.account" type="text" placeholder="登录用，唯一" />
          </label>
          <label class="field">
            <span>昵称</span>
            <input v-model="regForm.nickname" type="text" placeholder="别人看到的名字" />
          </label>
          <label class="field">
            <span>密码</span>
            <div class="pwd">
              <input
                v-model="regForm.password"
                :type="showRegPwd ? 'text' : 'password'"
                placeholder="6-32 位"
                autocomplete="new-password"
              />
              <button
                type="button"
                class="eye"
                :title="showRegPwd ? '隐藏密码' : '显示密码'"
                :aria-label="showRegPwd ? '隐藏密码' : '显示密码'"
                @click="showRegPwd = !showRegPwd"
              >
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                  <circle cx="12" cy="12" r="3" />
                  <path v-if="!showRegPwd" d="M3.5 3.5l17 17" />
                </svg>
              </button>
            </div>
          </label>
          <label class="field">
            <span>确认密码</span>
            <div class="pwd">
              <input
                v-model="regForm.confirm"
                :type="showRegConfirm ? 'text' : 'password'"
                placeholder="再输一次"
                autocomplete="new-password"
                @keyup.enter="onRegister"
              />
              <button
                type="button"
                class="eye"
                :title="showRegConfirm ? '隐藏密码' : '显示密码'"
                :aria-label="showRegConfirm ? '隐藏密码' : '显示密码'"
                @click="showRegConfirm = !showRegConfirm"
              >
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
                  <circle cx="12" cy="12" r="3" />
                  <path v-if="!showRegConfirm" d="M3.5 3.5l17 17" />
                </svg>
              </button>
            </div>
          </label>

          <button class="primary" :disabled="loading" @click="onRegister">
            {{ loading ? '提交中…' : '注册' }}
          </button>

          <button class="switch" @click="mode = 'login'">已有账号，回登录</button>
        </template>

        <div v-if="USE_MOCK" class="mock">Mock 模式：账号密码随便填，直接登录就能看界面</div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.stage {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 384px;
  gap: 72px;
  align-items: center;
  width: 100%;
  max-width: 940px;
}

/* ---------- 品牌 ---------- */
.brand {
  min-width: 0;
  animation: fadeUp 0.5s cubic-bezier(0.22, 1, 0.36, 1);
}

@keyframes fadeUp {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.logo {
  width: 56px;
  height: 56px;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #04231a;
  background: linear-gradient(145deg, #6deebb, #22c58a);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.65),
    0 16px 40px -14px rgba(61, 220, 151, 0.9);
  margin-bottom: 26px;
}

.brand h1 {
  margin: 0;
  font-size: 46px;
  font-weight: 650;
  letter-spacing: -1.4px;
  color: #fff;
  line-height: 1;
}

.brand h1 span {
  color: var(--accent);
  margin: 0 2px;
}

.slogan {
  margin: 14px 0 30px;
  font-size: 14.5px;
  color: var(--text-2);
  letter-spacing: 0.2px;
}

.points {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.points li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--text-3);
  letter-spacing: 0.2px;
}

.points i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--accent);
  box-shadow: 0 0 8px rgba(61, 220, 151, 0.9);
  flex: none;
}

/* ---------- 表单卡 ---------- */
.card {
  border-radius: 26px;
  padding: 34px 30px 26px;
  animation: fadeUp 0.5s cubic-bezier(0.22, 1, 0.36, 1) 0.08s backwards;
}

.card h2 {
  margin: 0;
  font-size: 21px;
  font-weight: 600;
  color: #fff;
  letter-spacing: 0.2px;
}

.sub {
  margin: 7px 0 24px;
  font-size: 12.5px;
  color: var(--text-3);
}

.field {
  display: block;
  margin-bottom: 14px;
}

.field span {
  display: block;
  font-size: 11.5px;
  letter-spacing: 0.4px;
  color: var(--text-3);
  margin-bottom: 7px;
}

.field input {
  width: 100%;
  height: 44px;
  padding: 0 14px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.1);
  outline: none;
  font-size: 14px;
  color: var(--text);
  transition: border-color 0.16s, background 0.16s, box-shadow 0.16s;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.1);
}

.field input::placeholder {
  color: rgba(255, 255, 255, 0.4);
}

.field input:focus {
  border-color: rgba(61, 220, 151, 0.45);
  background: rgba(255, 255, 255, 0.07);
  box-shadow: 0 0 0 3px rgba(61, 220, 151, 0.1);
}

/* 密码框 + 右侧小眼睛 */
.pwd {
  position: relative;
}

.pwd input {
  display: block;
  padding-right: 44px;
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
  border-radius: 9px;
  background: transparent;
  color: var(--text-3);
  cursor: pointer;
  transition: color 0.16s, background 0.16s;
}

.eye:hover {
  color: var(--accent);
  background: rgba(255, 255, 255, 0.09);
}

.eye:active {
  transform: translateY(-50%) scale(0.92);
}

.primary {
  width: 100%;
  height: 44px;
  margin-top: 8px;
  border: 0;
  border-radius: 12px;
  font-size: 14.5px;
  font-weight: 600;
  color: #04231a;
  background: linear-gradient(145deg, #5eeab0, #22c58a);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.6),
    0 12px 28px -10px rgba(61, 220, 151, 0.9);
  cursor: pointer;
  transition: transform 0.14s, box-shadow 0.14s;
}

.primary:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.65),
    0 16px 32px -10px rgba(61, 220, 151, 1);
}

.primary:active:not(:disabled) {
  transform: translateY(0);
}

.primary:disabled {
  opacity: 0.65;
  cursor: wait;
}

.switch {
  display: block;
  width: 100%;
  margin-top: 16px;
  border: 0;
  background: transparent;
  color: var(--text-3);
  font-size: 12.5px;
  cursor: pointer;
  padding: 6px;
  transition: color 0.16s;
}
.switch:hover {
  color: var(--accent);
}

.mock {
  margin-top: 18px;
  padding: 10px 13px;
  border-radius: 11px;
  background: rgba(251, 191, 92, 0.09);
  border: 1px solid rgba(251, 191, 92, 0.18);
  color: #f3c984;
  font-size: 11.5px;
  line-height: 1.6;
  text-align: center;
}

/* ---------- 窄屏 ---------- */
@media (max-width: 860px) {
  .stage {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
    max-width: 400px;
  }
  .brand {
    display: none;
  }
}
</style>
