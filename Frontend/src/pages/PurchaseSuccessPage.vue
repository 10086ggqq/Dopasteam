<template>
  <div class="success-page">
    <CheckoutHeader step="done" />

    <div v-if="order" class="page_content co-content">
      <div class="co-layout">
        <div class="co-main">
          <div class="thanks">
            <div class="check"><svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12.5 9.5 18 20 6"/></svg></div>
            <h1>感谢您的购买！</h1>
            <p>您的交易已完成。游戏已添加至您的 Steam 游戏库，现在可以开始游玩了。</p>
          </div>

          <div class="co-card receipt">
            <div class="co-items">
              <div v-for="it in order.items" :key="it.id" class="co-item">
                <router-link class="cap" :to="`/app/${it.gameId}`"><img :src="gameImg({ id: it.gameId }, 'capsule_231x87.jpg')" :alt="it.gameName" /></router-link>
                <router-link class="name" :to="`/app/${it.gameId}`">{{ it.gameName }}</router-link>
                <span class="price">{{ formatPrice(it.price) }}</span>
              </div>
            </div>
            <div class="co-row"><span>小计:</span><span>{{ formatPrice(subtotal) }}</span></div>
            <div class="co-row total"><span>合计:</span><span>{{ formatPrice(order.totalAmount) }}</span></div>
            <div class="co-meta">
              <div class="meta-row">订单号:</div>
              <div class="meta-val mono">{{ order.orderNo }}</div>
              <div class="meta-row">日期:</div>
              <div class="meta-val">{{ order.payTime }}</div>
              <div class="meta-row">支付方式:</div>
              <div class="meta-val green">{{ payName }}</div>
              <div class="meta-row">Steam 帐户:</div>
              <div class="meta-val">{{ accountName }}</div>
            </div>
            <div class="co-actions">
              <router-link class="btn btnv6_white_transparent btn_co grey" to="/"><span>返回商店</span></router-link>
              <router-link class="btn btn_green_steamui btn_co big" to="/library"><span>查看我的游戏库</span></router-link>
            </div>
          </div>
          <p class="email-tip">一封确认邮件已发送到您的邮箱（假装的）。如需帮助，请联系 Steam 客服。</p>
        </div>

        <aside class="co-side">
          <div class="co-box">
            <h2>在 <span class="brand">STEAM</span> 上购物</h2>
            <p>您的购买已确认。您可以在游戏库中找到这些游戏，并通过 Steam 客户端随时下载安装。</p>
            <h3>接下来</h3>
            <p>安装 Steam 客户端，登录您的帐户，即可在“库”中查看并开始游玩。</p>
          </div>
        </aside>
      </div>
    </div>
    <div v-else class="co-loading">加载中...</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, formatPrice } from '../utils/format'
import CheckoutHeader from '../components/CheckoutHeader.vue'

const props = defineProps({ orderId: { type: String, required: true } })
const store = useUserStore()
const order = ref(null)
const PAY_NAMES = { alipay: '支付宝', wechat: '微信支付', unionpay: '银联卡', card: 'Visa / MasterCard 信用卡' }
const payName = computed(() => PAY_NAMES[order.value?.payMethod] || order.value?.payMethod || '-')
const subtotal = computed(() => (order.value?.items || []).reduce((s, it) => s + Number(it.price || 0), 0))
const accountName = computed(() => store.user?.username || store.user?.name || '')

onMounted(async () => {
  const res = await api.orderDetail(props.orderId)
  if (res.code === 200) order.value = res.data
})
</script>

<style scoped>
.success-page { min-height: 100vh; padding-bottom: 60px; }
.co-content { padding: 0 16px; }
.co-layout { display: grid; grid-template-columns: minmax(0, 1fr) 393px; gap: 25px; padding-top: 37px; align-items: start; }
.thanks { display: flex; flex-direction: column; align-items: flex-start; gap: 6px; margin-bottom: 18px; color: #fff; }
.check { width: 44px; height: 44px; border-radius: 50%; background: #588a1b; display: flex; align-items: center; justify-content: center; margin-bottom: 4px; }
.thanks h1 { font-size: 26px; line-height: 30px; font-weight: 500; }
.thanks p { font-size: 14px; line-height: 20px; color: #c6d4df; }
.co-card { background: rgba(0,0,0,.3); border-radius: 2px; }
.co-items { padding: 8px 16px; }
.co-item { display: flex; align-items: center; gap: 14px; padding: 7px 0; }
.co-item .cap { flex: none; }
.co-item .cap img { width: 120px; height: 45px; object-fit: cover; display: block; background: #000; }
.co-item .name { font-size: 14px; color: #fff; flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.co-item .name:hover { color: #67c1f5; }
.co-item .price { font-size: 14px; color: #fff; }
.co-row { display: flex; justify-content: space-between; padding: 16px; font-size: 13px; color: #dfe3e6; border-top: 1px solid rgba(0,0,0,.45); }
.co-row.total { font-size: 14px; color: #fff; }
.co-meta { padding: 18px 16px 12px; font-size: 12px; line-height: 17px; }
.meta-row { display: flex; justify-content: space-between; color: #8f98a0; }
.meta-val { color: #c6d4df; margin-bottom: 6px; }
.meta-val.green { color: #8bc53f; }
.mono { font-family: Consolas, Menlo, monospace; }
.co-actions { display: flex; justify-content: flex-end; gap: 8px; padding: 16px 16px 24px; margin-top: 10px; border-top: 1px solid rgba(0,0,0,.45); }
.btn_co > span { padding: 0 15px; font-size: 13px; line-height: 30px; }
.btn_co.big > span { padding: 0 20px; font-size: 14px; line-height: 32px; }
.btn_co.grey { margin-right: auto; }
.email-tip { font-size: 11px; color: #8f98a0; padding: 10px 16px 0; }
.co-box { background: rgba(0,0,0,.3); border-radius: 2px; padding: 22px 20px 24px; font-size: 12px; color: #c6d4df; line-height: 21px; }
.co-box h2 { font-size: 16px; font-weight: 700; color: #fff; margin-bottom: 10px; }
.co-box h3 { font-size: 14px; font-weight: 700; color: #fff; margin: 20px 0 10px; }
.co-box p { margin-bottom: 10px; }
.co-box .brand { font-weight: 900; letter-spacing: .5px; }
.co-loading { padding: 80px 16px; text-align: center; color: var(--text-dim); font-size: 14px; }
@media (max-width: 900px) {
  .co-layout { grid-template-columns: 1fr; gap: 16px; padding-top: 16px; }
  .co-content { padding: 0 12px; }
  .co-item { flex-wrap: wrap; }
  .co-item .name { white-space: normal; }
  .co-actions { flex-wrap: wrap; }
  .co-actions .btn, .co-actions .btn > span { width: 100%; }
  .btn_co.grey { margin-right: 0; }
}
</style>
