<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="logo"><BrandLogo :size="32" /></div>
      <h1>创建账户</h1>
      <p class="sub">加入 Steam，发现、游玩并互动</p>

      <form @submit.prevent="submit">
        <label class="field-label" for="username">账户名称</label>
        <input id="username" v-model="form.username" type="text" autocomplete="username" spellcheck="false" />
        <div class="hint">账户名称用于登录，3~20 个字符</div>

        <label class="field-label" for="name">昵称</label>
        <input id="name" v-model="form.name" type="text" />
        <div class="hint">该名称将显示给其他玩家（可不填，默认与账户名称相同）</div>

        <label class="field-label" for="email">邮件地址</label>
        <input id="email" v-model="form.email" type="email" autocomplete="email" />

        <label class="field-label" for="password">密码</label>
        <input id="password" v-model="form.password" type="password" autocomplete="new-password" />
        <div class="hint">至少 6 位字符</div>

        <label class="field-label" for="country">国家/地区</label>
        <select id="country" v-model="form.country">
          <option>中国</option><option>中国香港</option><option>中国台湾</option><option>日本</option><option>韩国</option><option>美国</option><option>新加坡</option>
        </select>

        <div class="limit-hint">为防止批量注册，每个 IP 和每台设备一个月内限注册 1 个账号，全站用户上限为 200 人。</div>

        <label class="agree">
          <input v-model="form.agree" type="checkbox" />
          <span>我已年满 13 周岁，并同意 <a href="javascript:void(0)">Steam 订户协议</a> 中的条款且已阅读 <a href="javascript:void(0)">隐私政策</a>。</span>
        </label>

        <div v-if="msg" class="error">{{ msg }}</div>

        <button type="submit" class="primary-btn" :disabled="loading">{{ loading ? '请稍候...' : '继续' }}</button>
      </form>

      <div class="create">
        <h2>已有账户？</h2>
        <p>登录以访问您的游戏库、愿望单和购物车。</p>
        <router-link class="btn btnv6_lightblue_blue btn_large create-btn" to="/login"><span>登录 Steam</span></router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { getDeviceFingerprint } from '../utils/device'
import BrandLogo from '../components/BrandLogo.vue'

const router = useRouter()
const store = useUserStore()
const form = reactive({ username: '', name: '', email: '', password: '', country: '中国', agree: false })
const msg = ref('')
const loading = ref(false)

async function submit() {
  msg.value = ''
  if (!form.agree) { msg.value = '请先同意 Steam 订户协议和隐私政策'; return }
  loading.value = true
  try {
    // 携带设备指纹（Canvas/WebGL/硬件特征哈希），后端据此限制同一设备每月只能注册一次
    const deviceId = getDeviceFingerprint()
    const res = await api.register({ username: form.username.trim(), password: form.password, name: form.name.trim(), email: form.email.trim(), deviceId })
    if (res.code === 200) {
      const login = await api.login({ username: form.username.trim(), password: form.password })
      if (login.code === 200) {
        localStorage.setItem('token', login.data.tokenInfo.tokenValue)
        await store.fetchMe()
      }
      router.replace('/')
    } else {
      msg.value = res.msg || '注册失败'
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { min-height: calc(100vh - 150px); background: var(--store-bg); display: flex; justify-content: center; padding: 40px 16px 60px; }
.auth-card { width: 620px; max-width: 100%; background: #171a21; border-radius: 4px; padding: 40px 60px 48px; box-shadow: 0 0 24px rgba(0,0,0,.5); text-align: center; }
.logo { display: flex; justify-content: center; margin: 0 auto 24px; }
h1 { font-size: 32px; font-weight: 700; color: #fff; line-height: 36px; }
.sub { font-size: 15px; color: #acb2b8; margin: 6px 0 28px; }
form { text-align: left; }
.field-label { display: block; font-size: 13px; color: #dcdedf; margin: 0 0 4px; }
input[type=text], input[type=email], input[type=password] { width: 100%; height: 44px; background: #1b2838; border: 1px solid #3d4450; border-radius: 2px;
  color: #fff; font-size: 15px; padding: 0 12px; margin-bottom: 6px; outline: none; font-family: var(--font); }
input:focus { border-color: #67c1f5; }
.hint { font-size: 11px; color: #8b929a; margin-bottom: 14px; }
select { width: 100%; height: 44px; background: #1b2838; border: 1px solid #3d4450; border-radius: 2px; color: #fff; font-size: 15px; padding: 0 12px; margin-bottom: 10px; outline: none; font-family: var(--font); }
.limit-hint { font-size: 12px; color: #8b929a; line-height: 18px; margin-bottom: 14px; background: rgba(255,255,255,.04); padding: 8px 10px; border-radius: 2px; }
.agree { display: flex; gap: 8px; align-items: flex-start; font-size: 12px; color: #c6d4df; line-height: 18px; margin: 6px 0 16px; }
.agree input { margin-top: 3px; accent-color: #4cb2ff; }
.error { background: #8a2d2d; color: #fff; font-size: 13px; padding: 8px 12px; border-radius: 2px; margin-bottom: 14px; }
.primary-btn { width: 100%; height: 46px; border: 0; border-radius: 2px; background: #4cb2ff; color: #fff; font-size: 16px; font-weight: 500; cursor: pointer; font-family: var(--font); }
.primary-btn:hover { background: #6cc3ff; }
.create { margin-top: 30px; border-top: 1px solid #2a3f5a; padding-top: 24px; }
.create h2 { font-size: 18px; color: #fff; font-weight: 500; margin-bottom: 6px; }
.create p { font-size: 13px; color: #acb2b8; line-height: 18px; margin-bottom: 14px; }
.create-btn { width: 100%; }
.create-btn > span { width: 100%; font-weight: 700; color: #2b5066; }

@media (max-width: 900px) {
  .auth-page { padding: 16px 12px 40px; }
  .auth-card { padding: 28px 18px 32px; }
}
</style>
