<template>
  <div class="list-page">
    <div class="page_content wide">
      <div class="page-header">
        <h1>购买记录</h1>
        <p>{{ orders.length }} 笔订单</p>
        <router-link class="btn btn_green_steamui btn_small link" to="/library"><span>查看游戏库</span></router-link>
      </div>

      <div v-if="loading" class="tip">加载中...</div>
      <div v-else-if="!orders.length" class="empty">
        <p>您还没有购买记录。</p>
        <router-link class="btn btnv6_lightblue_blue btn_medium" to="/"><span>浏览 Steam 商店</span></router-link>
      </div>

      <table v-else class="orders">
        <thead>
          <tr><th>日期</th><th>商品</th><th>订单号</th><th>付款方式</th><th class="r">总价</th><th>状态</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-for="o in orders" :key="o.id">
            <td class="nowrap" data-label="日期">{{ o.createTime }}</td>
            <td class="cell-items" data-label="商品"><div v-for="it in o.items" :key="it.id" class="item"><router-link :to="`/app/${it.gameId}`">{{ it.gameName }}</router-link></div></td>
            <td class="nowrap mono" data-label="订单号">{{ o.orderNo }}</td>
            <td data-label="付款方式">{{ payName(o.payMethod) }}</td>
            <td class="r" data-label="总价">{{ formatPrice(o.totalAmount) }}</td>
            <td data-label="状态"><span class="status" :class="o.status === 1 ? 'paid' : 'pending'">{{ o.status === 1 ? '已完成' : '待支付' }}</span></td>
            <td class="r cell-link">
              <router-link v-if="o.status === 1" class="link" :to="`/checkout/success/${o.id}`">详情</router-link>
              <router-link v-else class="link" :to="`/checkout/${o.id}`">继续支付</router-link>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { formatPrice } from '../utils/format'

const orders = ref([])
const loading = ref(true)
const PAY_NAMES = { alipay: '支付宝', wechat: '微信支付', unionpay: '银联卡', card: 'Visa / MasterCard 信用卡' }
const payName = (m) => PAY_NAMES[m] || m || '-'

onMounted(async () => {
  const res = await api.orderList()
  if (res.code === 200) orders.value = res.data || []
  loading.value = false
})
</script>

<style scoped>
.list-page { min-height: 500px; padding-bottom: 40px; }
.page_content.wide { width: var(--page-width); max-width: 100%; margin: 0 auto; padding: 0 16px; }
.page-header { background: linear-gradient(90deg, #2a475e 0%, #1b2838 100%); padding: 16px 16px 14px; margin: 16px 0 0; display: flex; align-items: center; gap: 12px; }
.page-header h1 { font-size: 26px; line-height: 30px; color: #fff; font-weight: 400; }
.page-header p { font-size: 12px; color: #a7bacc; }
.page-header .link { margin-left: auto; }
.tip { padding: 40px; text-align: center; color: var(--text-dim); }
.empty { text-align: center; padding: 70px 40px; }
.empty p { font-size: 15px; color: #c6d4df; margin-bottom: 20px; }
.orders { width: 100%; border-collapse: collapse; margin-top: 16px; }
.orders th { font-size: 12px; font-weight: 400; text-transform: uppercase; color: #8f98a0; text-align: left; padding: 10px; background: rgba(0,0,0,.3); }
.orders td { font-size: 13px; padding: 12px 10px; border-bottom: 1px solid rgba(0,0,0,.3); vertical-align: top; color: #c6d4df; }
.orders tr:hover td { background: rgba(255,255,255,.04); }
.item { line-height: 20px; }
.mono { font-family: Consolas, monospace; color: #a7bacc; }
.nowrap { white-space: nowrap; }
.r { text-align: right; }
.status { font-size: 11px; padding: 1px 8px; border-radius: 2px; }
.status.paid { background: #588a1b; color: #d2efa9; }
.status.pending { background: #8a6d2f; color: #ffe9a8; }
.link { font-size: 12px; }

/* 手机端：表格转为逐条卡片 */
@media (max-width: 900px) {
  .page_content.wide { padding: 0 12px; }
  .page-header { margin-top: 12px; padding: 12px; flex-wrap: wrap; }
  .page-header .link { margin-left: 0; }
  .orders, .orders tbody, .orders tr, .orders td { display: block; width: auto; }
  .orders thead { display: none; }
  .orders tr { background: rgba(0,0,0,.3); padding: 8px 12px; margin-bottom: 10px; border: 1px solid rgba(255,255,255,.08); }
  .orders td { display: flex; justify-content: space-between; gap: 12px; padding: 4px 0; border: 0; font-size: 13px; }
  .orders td::before { content: attr(data-label); color: #8f98a0; font-size: 12px; flex: none; }
  .orders td.r { text-align: left; }
  .orders td.cell-items { display: block; }
  .orders td.cell-items::before { display: block; margin-bottom: 2px; }
  .orders td.cell-link { justify-content: flex-end; }
  .orders td.cell-link::before { display: none; }
  .orders tr:hover td { background: none; }
  .link { font-size: 14px; }
}
</style>
