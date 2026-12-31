<template>
  <div class="checkout-page">
    <CheckoutHeader :step="step - 1" />

    <div v-if="order" class="page_content co-content">
      <div class="co-layout">
        <div class="co-main">
          <!-- 第 1 步：支付方式 -->
          <template v-if="step === 1">
            <h1 class="co-title">支付方式</h1>
            <div class="co-card">
              <p class="co-p">请选择一种支付方式。</p>
              <div class="co-select-wrap">
                <select v-model="payMethod" class="co-select" aria-label="支付方式">
                  <option v-for="p in payMethods" :key="p.id" :value="p.id">{{ p.name }}</option>
                </select>
              </div>
              <p class="co-note">若您的账单地址不在中国（大陆），请<a href="javascript:void(0)">设置您的商店地区偏好</a></p>
              <p class="co-p gap">下订单之前，您有机会检查您的订单。</p>
              <div class="co-actions">
                <button type="button" class="btn btn_green_steamui btn_co" @click="step = 2"><span>继续</span></button>
              </div>
            </div>
          </template>

          <!-- 第 2 步：复核 + 购买 -->
          <template v-else>
            <div class="co-card review">
              <div class="co-items">
                <div v-for="it in order.items" :key="it.id" class="co-item">
                  <router-link class="cap" :to="`/app/${it.gameId}`"><img :src="gameImg({ id: it.gameId }, 'capsule_231x87.jpg')" :alt="it.gameName" /></router-link>
                  <router-link class="name" :to="`/app/${it.gameId}`">{{ it.gameName }}</router-link>
                  <PlatformIcons v-if="platforms[it.gameId]" :game="platforms[it.gameId]" />
                  <span class="price">{{ formatPrice(it.price) }}</span>
                </div>
              </div>
              <div class="co-row"><span>小计:</span><span>{{ formatPrice(subtotal) }}</span></div>
              <div class="co-row total"><span>合计:</span><span>{{ formatPrice(order.totalAmount) }}</span></div>

              <div class="points-banner">
                <div class="deco" aria-hidden="true">
                  <svg v-for="i in 6" :key="i" viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="#fff" stroke-width="1.4"><circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 3.6-7 8-7s8 3 8 7"/></svg>
                </div>
                <span class="txt">从此次购买中获取 Steam 点数</span>
                <span class="pts">
                  <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true"><circle cx="12" cy="12" r="11" fill="#fff"/><circle cx="12" cy="12" r="9" fill="#2b5d8f"/><path d="M9 7.5h6a2.5 2.5 0 0 1 0 5h-4V17H9V7.5Zm2 2v1h4a.5.5 0 0 0 0-1h-4Z" fill="#fff"/></svg>
                  {{ formatCount(points) }}
                </span>
              </div>

              <div class="co-meta">
                <div class="meta-row"><span>支付方式:</span><a class="change" href="javascript:void(0)" @click="step = 1">(更改)</a></div>
                <div class="meta-val green">{{ currentPay.name }}</div>
                <div class="meta-row">Steam 帐户:</div>
                <div class="meta-val">{{ accountName }}</div>
              </div>

              <label class="agree">
                <input v-model="agreed" type="checkbox" @change="agreeError = false" />
                <span>我同意<a href="javascript:void(0)">《Steam 订户协议》</a>中的条款（最后更新于2024 年 9 月 26 日。）</span>
              </label>
              <div v-if="agreeError" class="agree-error">请先勾选同意《Steam 订户协议》中的条款。</div>
              <div v-if="payError" class="agree-error">{{ payError }}</div>

              <div class="notice">{{ currentPay.notice }}</div>
              <div class="co-actions">
                <button type="button" class="btn btn_green_steamui btn_co big" :disabled="paying" @click="pay">
                  <span>{{ paying ? '正在跳转，请稍候...' : currentPay.button }}</span>
                </button>
              </div>
            </div>
            <p v-if="emailDomain" class="email-tip">确认将通过电子邮件发送到您在 {{ emailDomain }} 的地址</p>
          </template>
        </div>

        <aside class="co-side">
          <div v-if="step === 1" class="co-box">
            <h2>支付方式</h2>
            <p>我们接受以下安全支付方式：</p>
            <PayIcons />
          </div>
          <div v-else class="co-box">
            <h2>在 <span class="brand">STEAM</span> 上购物</h2>
            <p>当您完成此笔交易后，款项会自您的支付方式中扣除，且您将收到一封电子邮件确认您的购买。</p>
            <h3>{{ currentPay.name }}用户提示</h3>
            <p v-for="t in currentPay.tips" :key="t">{{ t }}</p>
          </div>
        </aside>
      </div>
    </div>
    <div v-else-if="error" class="co-loading">{{ error }}</div>
    <div v-else class="co-loading">加载中...</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, formatPrice, formatCount } from '../utils/format'
import CheckoutHeader from '../components/CheckoutHeader.vue'
import PayIcons from '../components/PayIcons.vue'
import PlatformIcons from '../components/PlatformIcons.vue'

const props = defineProps({ orderId: { type: String, required: true } })
const router = useRouter()
const store = useUserStore()
const order = ref(null)
const error = ref('')
const step = ref(1)
const payMethod = ref('wechat')
const agreed = ref(false)
const agreeError = ref(false)
const payError = ref('')
const paying = ref(false)
const platforms = ref({})

// 支付方式及其在“复核 + 购买”页显示的说明（文案参照 Steam 国区结账页）
const basePayMethods = [
  { id: 'wechat', name: '微信支付', button: '跳转至微信支付',
    notice: '微信支付的交易经由微信网站授权。点击下方按钮以打开新的网页浏览器并开始交易。',
    tips: ['通过微信网站使用微信应用扫描二维码来完成您的购买。请注意，您的微信帐户必须已绑定一张中国的银行发行的有效的银行卡，否则支付将遭拒绝。',
           '此过程可能长达五分钟。一旦您同意支付后，您将收到一封电子邮件收据确认您的购买。'] },
  { id: 'alipay', name: '支付宝', button: '跳转至支付宝',
    notice: '支付宝的交易经由支付宝网站授权。点击下方按钮以打开新的网页浏览器并开始交易。',
    tips: ['通过支付宝网站登录您的支付宝帐户来完成您的购买。请注意，您的支付宝帐户必须已绑定一张中国的银行发行的有效的银行卡，否则支付将遭拒绝。',
           '此过程可能长达五分钟。一旦您同意支付后，您将收到一封电子邮件收据确认您的购买。'] },
  { id: 'unionpay', name: '银联卡', button: '跳转至银联在线支付',
    notice: '银联卡的交易经由银联在线支付授权。点击下方按钮以打开新的网页浏览器并开始交易。',
    tips: ['通过银联在线支付页面输入您的银行卡信息来完成您的购买。请注意，该银行卡必须已开通网上支付功能，否则支付将遭拒绝。',
           '此过程可能长达五分钟。一旦您同意支付后，您将收到一封电子邮件收据确认您的购买。'] },
  { id: 'card', name: 'Visa / MasterCard 信用卡', button: '跳转至信用卡支付',
    notice: '信用卡的交易经由支付网关授权。点击下方按钮以打开新的网页浏览器并开始交易。',
    tips: ['通过支付网关页面输入您的信用卡信息来完成您的购买。',
           '此过程可能长达五分钟。一旦您同意支付后，您将收到一封电子邮件收据确认您的购买。'] },
]
const payMethods = computed(() => {
  const bal = Number(store.user?.balance || 0)
  const total = Number(order.value?.totalAmount || 0)
  return [...basePayMethods, {
    id: 'balance',
    name: `钱包余额（可用 ${formatPrice(bal)}）`,
    button: '使用钱包余额支付',
    notice: bal >= total ? '本次购买将直接从您的钱包余额中扣款。' : '您的钱包余额不足，请更换支付方式，或接收好友赠送的数字礼物卡。',
    tips: ['钱包余额来自您接收的数字礼物卡，可直接用于购买游戏。',
           '若余额不足，可选择其他在线支付方式完成购买。'],
  }]
})
const currentPay = computed(() => payMethods.value.find((p) => p.id === payMethod.value) || payMethods.value[0])

const subtotal = computed(() => (order.value?.items || []).reduce((s, it) => s + Number(it.price || 0), 0))
// Steam 点数：国区约每 ¥1 对应 14.94 点（¥99 → 1,479）
const points = computed(() => Math.round(Number(order.value?.totalAmount || 0) * 14.94))
const accountName = computed(() => store.user?.username || store.user?.name || '')
const emailDomain = computed(() => (store.user?.email || '').split('@')[1] || '')

async function load() {
  const res = await api.orderDetail(props.orderId)
  if (res.code === 200) {
    if (res.data.status === 1) { router.replace(`/checkout/success/${res.data.id}`); return }
    order.value = res.data
    // 订单项只有游戏 ID，补取平台信息用于显示 Windows / macOS 图标
    const list = await Promise.all((res.data.items || []).map((it) => api.gameDetail(it.gameId).catch(() => null)))
    const map = {}
    res.data.items.forEach((it, i) => { if (list[i]?.code === 200) map[it.gameId] = list[i].data })
    platforms.value = map
  } else {
    error.value = res.msg || '订单不存在'
  }
}

async function pay() {
  if (paying.value) return
  if (!agreed.value) { agreeError.value = true; return }
  paying.value = true
  payError.value = ''
  try {
    // 模拟跳转到支付网站并完成付款（钱包余额支付无需跳转，但沿用统一交互）
    await new Promise((r) => setTimeout(r, 900))
    const res = await api.pay(order.value.id, payMethod.value)
    if (res.code === 200) {
      await store.fetchMe()
      router.replace(`/checkout/success/${order.value.id}`)
    } else {
      payError.value = res.msg || '支付失败，请重试'
    }
  } catch (e) {
    payError.value = (e && (e.msg || e.message)) || '网络异常，支付未完成，请稍后重试'
  } finally {
    paying.value = false
  }
}

onMounted(() => {
  load()
  store.fetchMe()
})
</script>

<style scoped>
.checkout-page { min-height: 100vh; padding-bottom: 60px; }
.co-content { padding: 0 16px; }
.co-layout { display: grid; grid-template-columns: minmax(0, 1fr) 393px; gap: 25px; padding-top: 37px; align-items: start; }
.co-title { font-size: 26px; line-height: 30px; color: #fff; font-weight: 500; margin-bottom: 11px; }
.co-card { background: rgba(0,0,0,.3); border-radius: 2px; }
.co-p { font-size: 14px; color: #c6d4df; line-height: 20px; padding: 24px 16px 0; }
.co-p.gap { padding-top: 40px; }
.co-select-wrap { padding: 6px 16px 0; }
.co-select { width: 251px; max-width: 100%; height: 31px; appearance: none; -webkit-appearance: none; background: #1b2838
  url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 12 12' width='12' height='12'%3E%3Cpath fill='%23fff' d='M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z'/%3E%3C/svg%3E") no-repeat right 8px center;
  border: 1px solid #a7bacc; border-radius: 2px; color: #fff; font-size: 14px; padding: 0 28px 0 8px; font-family: var(--font); outline: none; }
.co-note { font-size: 12px; color: #8f98a0; line-height: 18px; padding: 16px 16px 0; }
.co-note a { color: #c6d4df; text-decoration: underline; }
.co-actions { display: flex; justify-content: flex-end; padding: 0 16px 34px; margin-top: 24px; }
.btn_co > span { padding: 0 15px; font-size: 13px; line-height: 29px; }
.btn_co.big > span { padding: 0 20px; font-size: 14px; line-height: 32px; }

/* 第 2 步 */
.co-items { padding: 8px 16px; }
.co-item { display: flex; align-items: center; gap: 14px; padding: 7px 0; }
.co-item .cap { flex: none; }
.co-item .cap img { width: 120px; height: 45px; object-fit: cover; display: block; background: #000; }
.co-item .name { font-size: 14px; color: #fff; flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.co-item .name:hover { color: #67c1f5; }
.co-item .price { font-size: 14px; color: #fff; }
.co-row { display: flex; justify-content: space-between; padding: 16px; font-size: 13px; color: #dfe3e6; border-top: 1px solid rgba(0,0,0,.45); }
.co-row.total { font-size: 14px; color: #fff; }
.points-banner { position: relative; overflow: hidden; margin: 8px -12px; height: 59px; padding: 0 20px; display: flex; align-items: center; justify-content: space-between;
  background: linear-gradient(90deg, #5fa3dc 0%, #3f7fb9 55%, #2b5d8f 100%); color: #fff; font-size: 14px; font-weight: 500; }
.points-banner .deco { position: absolute; inset: 0; display: flex; align-items: center; gap: 56px; padding-left: 150px; opacity: .16; pointer-events: none; }
.points-banner .txt, .points-banner .pts { position: relative; }
.points-banner .pts { display: inline-flex; align-items: center; gap: 6px; }
.co-meta { padding: 18px 16px 12px; font-size: 12px; line-height: 17px; }
.meta-row { display: flex; justify-content: space-between; color: #8f98a0; }
.meta-val { color: #c6d4df; margin-bottom: 6px; }
.meta-val.green { color: #8bc53f; }
.change { color: #c6d4df; font-size: 12px; }
.change:hover { color: #fff; }
.agree { display: flex; align-items: flex-start; gap: 8px; padding: 10px 16px 14px; font-size: 13px; color: #c6d4df; line-height: 18px; border-top: 1px solid rgba(0,0,0,.45); cursor: pointer; }
.agree input { width: 16px; height: 16px; margin: 1px 0 0; accent-color: #1a9fff; flex: none; }
.agree a { color: #c6d4df; text-decoration: underline; }
.agree a:hover { color: #fff; }
.agree-error { color: #ff7b7b; font-size: 12px; padding: 0 16px 8px; }
.notice { margin-left: 8px; background: rgba(255,255,255,.06); padding: 12px 16px; font-size: 13px; color: #c6d4df; line-height: 18px; }
.review .co-actions { margin-top: 54px; padding: 0 0 58px 16px; }
.email-tip { font-size: 11px; color: #8f98a0; padding: 10px 16px 0; }

/* 右栏 */
.co-box { background: rgba(0,0,0,.3); border-radius: 2px; padding: 22px 20px 24px; font-size: 12px; color: #c6d4df; line-height: 21px; }
.co-box h2 { font-size: 16px; font-weight: 700; color: #fff; margin-bottom: 10px; }
.co-box h3 { font-size: 14px; font-weight: 700; color: #fff; margin: 20px 0 10px; }
.co-box p { margin-bottom: 10px; }
.co-box .brand { font-weight: 900; letter-spacing: .5px; }
.co-loading { padding: 80px 16px; text-align: center; color: var(--text-dim); font-size: 14px; }

@media (max-width: 900px) {
  .co-layout { grid-template-columns: 1fr; gap: 16px; padding-top: 16px; }
  .co-content { padding: 0 12px; }
  .co-select { width: 100%; }
  .co-item { flex-wrap: wrap; }
  .co-item .name { white-space: normal; }
  .co-actions, .review .co-actions { padding: 0 16px 20px; margin-top: 24px; }
  .btn_co, .btn_co > span { width: 100%; }
  .points-banner { margin: 8px 0; }
  .notice { margin-left: 0; }
}
</style>
