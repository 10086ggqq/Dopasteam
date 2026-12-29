<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="logo"><BrandLogo :size="32" /></div>
      <h1>登录</h1>
      <p class="sub">到您的 Steam 帐户</p>

      <form @submit.prevent="submit">
        <label class="field-label" for="username">Steam 帐户名称</label>
        <input id="username" v-model="form.username" type="text" autocomplete="username" spellcheck="false" />

        <label class="field-label" for="password">密码</label>
        <input id="password" v-model="form.password" type="password" autocomplete="current-password" />

        <div v-if="msg" class="error">{{ msg }}</div>

        <button type="submit" class="primary-btn" :disabled="loading">{{ loading ? '登录中...' : '登录' }}</button>
        <a class="link" href="javascript:void(0)">忘记密码？</a>
      </form>

      <div class="create">
        <h2>创建一个帐户</h2>
        <p>免费且简单加入。享受专属优惠、自动更新以及更多类似功能。</p>
        <router-link class="btn btnv6_lightblue_blue btn_large create-btn" to="/register"><span>创建帐户</span></router-link>
      </div>
    </div>

    <div class="why">
      <div class="why-item"><div class="ico">🛒</div><div><strong>购买齐全</strong><br />成千上万的游戏，从独立佳作到 3A 大作</div></div>
      <div class="why-item"><div class="ico">💬</div><div><strong>加入社区</strong><br />与全球玩家一起讨论、创作与分享</div></div>
      <div class="why-item"><div class="ico">💾</div><div><strong>获取 Steam 客户端</strong><br />随时随地访问您的游戏库</div></div>
      <div class="why-item"><div class="ico">🎁</div><div><strong>独家优惠</strong><br />每日特卖与个性化折扣</div></div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import BrandLogo from '../components/BrandLogo.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const form = reactive({ username: '', password: '' })
const msg = ref('')
const loading = ref(false)

async function submit() {
  msg.value = ''
  if (!form.username.trim() || !form.password) { msg.value = '请输入账户名称和密码'; return }
  loading.value = true
  try {
    const res = await api.login({ username: form.username.trim(), password: form.password })
    if (res.code === 200) {
      localStorage.setItem('token', res.data.tokenInfo.tokenValue)
      await store.fetchMe()
      router.replace(String(route.query.redirect || '/'))
    } else {
      msg.value = res.msg || '登录失败'
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { min-height: calc(100vh - 150px); background: var(--store-bg); display: flex; flex-direction: column; align-items: center; padding: 40px 16px 60px; }
.auth-card { width: 620px; max-width: 100%; background: #171a21; border-radius: 4px; padding: 40px 60px 48px; box-shadow: 0 0 24px rgba(0,0,0,.5); text-align: center; }
.logo { display: flex; justify-content: center; margin: 0 auto 24px; }
h1 { font-size: 32px; font-weight: 700; color: #fff; line-height: 36px; }
.sub { font-size: 15px; color: #acb2b8; margin: 6px 0 28px; }

form { text-align: left; }
.field-label { display: block; font-size: 13px; color: #dcdedf; margin: 0 0 4px; }
input { width: 100%; height: 44px; background: #1b2838; border: 1px solid #3d4450; border-radius: 2px; color: #fff; font-size: 15px; padding: 0 12px;
  margin-bottom: 16px; outline: none; font-family: var(--font); }
input:focus { border-color: #67c1f5; }
.error { background: #8a2d2d; color: #fff; font-size: 13px; padding: 8px 12px; border-radius: 2px; margin-bottom: 14px; }
.primary-btn { width: 100%; height: 46px; border: 0; border-radius: 2px; background: #4cb2ff; color: #fff; font-size: 16px; font-weight: 500; cursor: pointer;
  font-family: var(--font); margin-top: 4px; }
.primary-btn:hover { background: #6cc3ff; }
.primary-btn:disabled { opacity: .6; cursor: default; }
.link { display: block; text-align: center; margin-top: 14px; font-size: 13px; }

.create { margin-top: 30px; border-top: 1px solid #2a3f5a; padding-top: 24px; }
.create h2 { font-size: 18px; color: #fff; font-weight: 500; margin-bottom: 6px; }
.create p { font-size: 13px; color: #acb2b8; line-height: 18px; margin-bottom: 14px; }
.create-btn { width: 100%; }
.create-btn > span { width: 100%; font-weight: 700; color: #2b5066; }

.why { width: 900px; max-width: 100%; margin-top: 48px; display: grid; grid-template-columns: repeat(4, 1fr); gap: 24px; }
.why-item { display: flex; gap: 12px; color: #acb2b8; font-size: 12px; line-height: 17px; text-align: left; }
.why-item strong { color: #fff; font-weight: 500; font-size: 13px; }
.ico { font-size: 24px; line-height: 1; }

@media (max-width: 900px) {
  .auth-page { padding: 16px 12px 40px; }
  .auth-card { padding: 28px 18px 32px; }
  .why { grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 28px; }
}
</style>
