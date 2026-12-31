<template>
  <div class="cart-page">
    <div class="page_content cart-content">
      <div class="cart-breadcrumb">
        <router-link to="/">主页</router-link><span class="gt">&gt;</span><span>您的购物车（{{ items.length }} 个项目）</span>
      </div>
      <h1 class="cart-title">您的购物车（{{ items.length }} 个项目）</h1>

      <div v-if="loading" class="tip">加载中...</div>

      <div v-else-if="!items.length" class="cart-empty">
        <p class="big">您的购物车是空的。</p>
        <p class="sub">浏览商店，找一款喜欢的游戏吧。</p>
        <router-link class="btn-blue" to="/"><span>继续购物</span></router-link>
      </div>

      <div v-else class="cart-layout">
        <div class="cart-left" ref="itemsRef">
          <div class="cart-items">
            <div v-for="c in items" :key="c.id" class="cart-item">
              <router-link class="cap" :to="`/app/${c.game.id}`"><img :src="gameImg(c.game, 'header_292x136.jpg')" :alt="c.game.name" /></router-link>
              <div class="item-info">
                <router-link class="name" :to="`/app/${c.game.id}`">{{ c.game.name }}</router-link>
                <div v-if="reviewText(c.game)" class="sub">{{ reviewText(c.game) }}</div>
              </div>
              <div class="item-plat"><PlatformIcons :game="c.game" /></div>
              <div class="item-price"><PriceBlock :game="c.game" /></div>

              <div class="item-foot">
                <div class="gift" :class="{ open: giftOpen === c.id }">
                  <a class="gift-btn" href="javascript:void(0)" :aria-expanded="giftOpen === c.id" aria-haspopup="menu" @click.stop="giftOpen = giftOpen === c.id ? null : c.id">
                    {{ c.gift ? '作为礼物购买' : '用于我的帐户' }}
                    <svg viewBox="0 0 12 12" width="10" height="10" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
                  </a>
                  <div v-if="giftOpen === c.id" class="popup gift-popup">
                    <a class="popup-menu-item" :class="{ active: !c.gift }" href="javascript:void(0)" @click="c.gift = false; giftOpen = null">用于我的帐户</a>
                    <a class="popup-menu-item" :class="{ active: c.gift }" href="javascript:void(0)" @click="c.gift = true; giftOpen = null">作为礼物购买...</a>
                  </div>
                </div>
                <div class="links">
                  <router-link v-if="c.added" class="added" to="/wishlist" title="此项目已在您的愿望单中，点击查看愿望单">已在愿望单</router-link>
                  <a v-else href="javascript:void(0)" title="添加至愿望单" @click="addToWishlist(c)">添加</a>
                  <span class="sep">|</span>
                  <a href="javascript:void(0)" @click="remove(c)">移除</a>
                </div>
              </div>
              <div v-if="c.gift" class="gift-note">礼物购买暂未开放，结算时该商品将购买到您自己的帐户。</div>
            </div>
          </div>
          <div v-if="wishError" class="wish-error" role="alert">
            <span>{{ wishError }}</span>
            <button type="button" aria-label="关闭提示" @click="wishError = ''">✕</button>
          </div>

          <!-- 特卖集换式卡牌进度 -->
          <div class="card-progress">
            <div class="cp-title">此次购买将使您获得 {{ cardCount }} 张 {{ saleName }} 集换式卡牌。</div>
            <div class="cp-label">到下一张卡牌的进度</div>
            <div class="cp-bar"><div class="fill" :style="{ width: cardProgress + '%' }"></div></div>
            <div class="cp-right">(每张卡牌大约要 {{ formatPrice(CARD_PRICE) }})</div>
            <div class="cp-note">特卖期间，在 Steam 商店进行购买，您将获得 {{ saleName }} 集换式卡牌。</div>
          </div>

          <div class="cart-buttons">
            <router-link class="btn-grey" to="/"><span>继续购物</span></router-link>
            <a class="btn-blue" href="javascript:void(0)" @click="checkout"><span>跳转至支付</span></a>
            <a class="remove-all" href="javascript:void(0)" @click="removeAll">移除所有项目</a>
          </div>

          <h2 class="rec-title">为您推荐</h2>
          <div class="rec-grid">
            <CapsuleCard v-for="g in recommended" :key="g.id" :game="g" img-type="header_292x136.jpg" />
          </div>
        </div>

        <aside class="cart-right">
          <div class="summary-box">
            <div class="row region">
              <label for="region">国家/地区</label>
              <div class="sel-wrap">
                <select id="region" v-model="region">
                  <option>中国（大陆）(¥)</option>
                  <option>中国香港 (HK$)</option>
                  <option>中国台湾 (NT$)</option>
                  <option>美国 (USD)</option>
                </select>
              </div>
            </div>
            <div class="row total"><span>预计总额</span><strong>{{ formatPrice(subtotal) }}</strong></div>
            <p class="tax">如适用，销售税将在付款时进行结算</p>
            <a class="btn-blue big" href="javascript:void(0)" @click="checkout"><span>跳转至支付</span></a>
          </div>

          <div class="license-box">
            <svg class="pic" viewBox="0 0 120 90" width="110" height="82" aria-hidden="true">
              <rect x="14" y="6" width="92" height="60" rx="3" fill="#3d4450"/>
              <rect x="19" y="11" width="82" height="50" fill="#1b2838"/>
              <rect x="24" y="16" width="46" height="30" rx="2" fill="#2a3f55"/>
              <rect x="24" y="16" width="46" height="7" rx="2" fill="#5c7e10"/>
              <rect x="27" y="27" width="30" height="4" fill="#67c1f5"/>
              <rect x="27" y="34" width="40" height="3" fill="#8f98a0"/>
              <rect x="27" y="40" width="34" height="3" fill="#8f98a0"/>
              <rect x="74" y="16" width="27" height="22" rx="2" fill="#3d4450"/>
              <rect x="74" y="42" width="27" height="4" fill="#4c6b22"/>
              <rect x="50" y="66" width="20" height="10" fill="#2a2f3a"/>
              <rect x="38" y="76" width="44" height="5" rx="2" fill="#3d4450"/>
              <path d="M30 72c-4 0-7 3-7 7v8h14v-8c0-4-3-7-7-7Zm0 3a3 3 0 1 1 0 6 3 3 0 0 1 0-6Z" fill="#fff"/>
            </svg>
            <div class="txt">购买数字产品将会授予该产品在 Steam 上的许可<br />请参见<a href="javascript:void(0)">《Steam 订户协议》</a>，了解完整条款和条件。</div>
          </div>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, formatPrice, reviewText } from '../utils/format'
import PriceBlock from '../components/PriceBlock.vue'
import CapsuleCard from '../components/CapsuleCard.vue'
import PlatformIcons from '../components/PlatformIcons.vue'

const router = useRouter()
const store = useUserStore()
const items = ref([])
const loading = ref(true)
const recommended = ref([])
const giftOpen = ref(null)
const wishError = ref('')
const region = ref('中国（大陆）(¥)')
const itemsRef = ref(null)

// 每张集换式卡牌大约对应的消费金额（国区）
const CARD_PRICE = 67.06
const subtotal = computed(() => items.value.reduce((s, c) => s + Number(c.game?.price || 0), 0))
const cardCount = computed(() => Math.floor(subtotal.value / CARD_PRICE))
const cardProgress = computed(() => (subtotal.value <= 0 ? 0 : ((subtotal.value - cardCount.value * CARD_PRICE) / CARD_PRICE) * 100))

// 当前所处的特卖名称（按月份推断：12~1 月冬季、6~7 月夏季、3~5 月春季、其余秋季）
const saleName = computed(() => {
  const d = new Date()
  const y = d.getFullYear()
  const m = d.getMonth() + 1
  if (m === 12) return `${y} 年冬季特卖`
  if (m <= 1) return `${y - 1} 年冬季特卖`
  if (m === 6 || m === 7) return `${y} 年夏季特卖`
  if (m >= 3 && m <= 5) return `${y} 年春季特卖`
  return `${y} 年秋季特卖`
})

async function load() {
  loading.value = true
  const res = await api.cartList()
  if (res.code === 200) items.value = res.data || []
  loading.value = false
  const r = await api.gamePage({ discount: 1, pageSize: 8, sort: 'reviews' })
  if (r.code === 200) recommended.value = (r.data.records || []).filter((g) => !items.value.some((c) => c.game?.id === g.id)).slice(0, 3)
}

// 点击“用于我的帐户”下拉以外的地方收起
function onDocClick(e) {
  if (giftOpen.value === null) return
  const path = typeof e.composedPath === 'function' ? e.composedPath() : [e.target]
  if (itemsRef.value && path.includes(itemsRef.value)) return
  giftOpen.value = null
}

async function addToWishlist(c) {
  if (!c || c.added || c._wishPending) return
  // 与 Steam 一致的乐观更新：先切换为已在愿望单并同步头部计数，失败再回滚
  const oldCount = store.wishlistCount
  c._wishPending = true
  c.added = true
  store.wishlistCount = oldCount + 1
  wishError.value = ''
  try {
    const res = await api.wishlistAdd(c.game.id)
    if (res && res.code === 200) {
      api.wishlistCount().then((r) => {
        if (r && r.code === 200 && typeof r.data === 'number') store.wishlistCount = r.data
      }).catch(() => {})
    } else {
      throw new Error((res && res.msg) || '')
    }
  } catch (e) {
    c.added = false
    store.wishlistCount = oldCount
    const reason = (e && (e.msg || e.message)) || ''
    wishError.value = reason ? `更新愿望单出错：${reason}` : '更新愿望单出错：向您的愿望单添加内容时出错。请稍后再试。'
  } finally {
    c._wishPending = false
  }
}

async function remove(c) {
  const res = await api.cartRemove(c.game.id)
  if (res.code === 200) {
    items.value = items.value.filter((x) => x.id !== c.id)
    await store.fetchMe()
  } else {
    alert(res.msg)
  }
}

async function removeAll() {
  if (!confirm('确定要移除购物车中的所有商品吗？')) return
  const res = await api.cartClear()
  if (res.code === 200) { items.value = []; await store.fetchMe() } else alert(res.msg)
}

async function checkout() {
  const res = await api.checkout()
  if (res.code === 200) {
    await store.fetchMe()
    router.push(`/checkout/${res.data.id}`)
  } else {
    alert(res.msg)
  }
}

onMounted(() => {
  load()
  document.addEventListener('click', onDocClick)
})
onBeforeUnmount(() => document.removeEventListener('click', onDocClick))
</script>

<style scoped>
.cart-page { min-height: 500px; padding-bottom: 40px; }
.cart-content { padding: 0 16px; }
.tip { padding: 60px; text-align: center; color: var(--text-dim); font-size: 14px; }

.cart-breadcrumb { padding-top: 26px; display: flex; align-items: center; gap: 8px; font-size: 12px; line-height: 16px; color: #dfe3e6; }
.cart-breadcrumb a { color: #b8bec4; }
.cart-breadcrumb a:hover { color: #fff; }
.cart-breadcrumb .gt { color: #8f98a0; }
.cart-title { margin-top: 10px; font-size: 26px; line-height: 30px; color: #fff; font-weight: 500; }
.cart-layout { display: grid; grid-template-columns: minmax(0, 1fr) 385px; gap: 23px; margin-top: 30px; align-items: start; }

/* 通用按钮：灰色 / Steam 蓝 */
.btn-grey, .btn-blue { display: inline-flex; align-items: center; justify-content: center; height: 35px; padding: 0 15px; font-size: 13px; font-weight: 500;
  color: #fff; border-radius: 2px; white-space: nowrap; }
.btn-grey { background: rgba(255,255,255,.14); }
.btn-grey:hover { background: rgba(255,255,255,.24); color: #fff; }
.btn-blue { background: #1a9fff; }
.btn-blue:hover { background: #3db2ff; color: #fff; }
.btn-blue.big { width: 100%; }

/* 商品卡片 */
.cart-items { display: flex; flex-direction: column; gap: 23px; }
.cart-item { display: grid; grid-template-columns: 200px minmax(0, 1fr) auto; grid-template-rows: 93px auto; column-gap: 14px; padding: 13px;
  background: rgba(0,0,0,.25); }
.cart-item .cap { grid-column: 1; grid-row: 1; }
.cart-item .cap img { width: 200px; height: 93px; object-fit: cover; display: block; background: #000; }
.item-info { grid-column: 2; grid-row: 1; align-self: start; padding-top: 5px; min-width: 0; }
.item-info .name { display: block; font-size: 14px; line-height: 20px; color: #fff; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-info .name:hover { color: #67c1f5; }
.item-info .sub { font-size: 12px; line-height: 17px; color: #b8bec4; margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-plat { grid-column: 2; grid-row: 1; align-self: end; }
.item-plat :deep(.pico) { width: 20px; height: 20px; opacity: 1; }
.item-price { grid-column: 3; grid-row: 1; align-self: end; padding-right: 2px; }
.item-foot { grid-column: 2 / -1; grid-row: 2; display: flex; justify-content: space-between; align-items: center; margin-top: 12px; }
.gift { position: relative; }
.gift-btn { display: inline-flex; align-items: center; gap: 8px; height: 24px; padding: 0 10px; background: rgba(255,255,255,.1); border: 1px solid rgba(255,255,255,.22);
  border-radius: 2px; color: #fff; font-size: 12px; line-height: 22px; }
.gift-btn:hover, .gift.open .gift-btn { background: #3d4450; color: #fff; }
.gift-popup { left: 0; top: calc(100% + 4px); min-width: 170px; }
.links { display: flex; align-items: center; gap: 8px; font-size: 12px; color: #a7bacc; }
.links a { color: #a7bacc; }
.links a:hover { color: #fff; text-decoration: underline; }
.links .sep { color: #5a6a78; }
.links .added, .links .added:hover { color: #8f98a0; text-decoration: none; }
.links a.added:hover { color: #fff !important; }
.wish-error { margin-top: 14px; padding: 9px 12px; background: rgba(160, 52, 52, .25); border: 1px solid rgba(224, 98, 98, .45); border-radius: 2px; color: #f5b8b8; font-size: 12px; line-height: 18px; display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.wish-error button { border: 0; background: none; color: #f5b8b8; cursor: pointer; font-size: 12px; padding: 2px 4px; }
.wish-error button:hover { color: #fff; }
.gift-note { grid-column: 2 / -1; font-size: 11px; color: #ffb84d; margin-top: 6px; }

/* 卡牌进度 */
.card-progress { margin-top: 23px; padding: 18px 13px 14px; background: rgba(0,0,0,.25); }
.cp-title { font-size: 13px; line-height: 18px; color: #67c1f5; }
.cp-label { font-size: 11px; line-height: 16px; color: #a7bacc; margin-top: 26px; }
.cp-bar { height: 4px; background: #4b5b6a; margin-top: 4px; }
.cp-bar .fill { height: 100%; background: #1a9fff; }
.cp-right { font-size: 11px; color: #a7bacc; text-align: right; margin-top: 4px; }
.cp-note { font-size: 11px; color: #a7bacc; margin-top: 22px; }

.cart-buttons { display: flex; align-items: center; gap: 17px; margin-top: 20px; }
.remove-all { margin-left: auto; font-size: 12px; color: #a7bacc; align-self: flex-start; }
.remove-all:hover { color: #fff; }

.rec-title { margin-top: 48px; font-size: 16px; line-height: 20px; color: #fff; font-weight: 500; }
.rec-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 21px; margin-top: 9px; }

/* 右栏 */
.summary-box { background: rgba(0,0,0,.25); padding: 11px 13px 13px; }
.row { display: flex; justify-content: space-between; align-items: center; }
.row.region { height: 34px; font-size: 12px; color: #dfe3e6; }
.sel-wrap select { height: 34px; width: 144px; max-width: 100%; appearance: none; -webkit-appearance: none; background: rgba(255,255,255,.08)
  url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 12 12' width='12' height='12'%3E%3Cpath fill='%23fff' d='M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z'/%3E%3C/svg%3E") no-repeat right 10px center;
  border: 1px solid rgba(255,255,255,.35); border-radius: 2px; color: #fff; font-size: 13px; padding: 0 26px 0 10px; font-family: var(--font); outline: none; cursor: pointer; }
.row.total { align-items: baseline; margin-top: 20px; font-size: 12px; color: #dfe3e6; }
.row.total strong { font-size: 14px; color: #fff; font-weight: 500; }
.tax { font-size: 11px; color: #a7bacc; margin-top: 6px; }
.summary-box .btn-blue { margin-top: 14px; }
.license-box { margin-top: 23px; background: rgba(0,0,0,.25); padding: 20px 16px; display: flex; gap: 14px; align-items: center; font-size: 12px; line-height: 20px; color: #dfe3e6; }
.license-box .pic { flex: none; }
.license-box a { color: #dfe3e6; text-decoration: underline; }
.license-box a:hover { color: #fff; }

.cart-empty { margin-top: 30px; padding: 60px 20px; background: rgba(0,0,0,.25); text-align: center; }
.cart-empty .big { font-size: 18px; color: #fff; }
.cart-empty .sub { font-size: 13px; color: #a7bacc; margin: 8px 0 20px; }

/* 手机端：参照 Steam 手机版购物车，单列堆叠，商品图通栏 */
@media (max-width: 900px) {
  .cart-content { padding: 0 12px; }
  .cart-breadcrumb { display: none; }
  .cart-title { margin-top: 16px; font-size: 24px; line-height: 30px; }
  .cart-layout { grid-template-columns: 1fr; gap: 16px; margin-top: 16px; }
  /* 让左右两栏的子块直接参与排列，汇总框紧跟在商品卡之后（与 Steam 手机版一致） */
  .cart-left, .cart-right { display: contents; }
  .cart-items { order: 1; }
  .summary-box { order: 2; }
  .card-progress { order: 3; }
  .cart-buttons { order: 4; }
  .rec-title { order: 5; margin-top: 8px; }
  .rec-grid { order: 6; }
  .license-box { order: 7; }
  .cart-items { gap: 16px; }
  .cart-item { grid-template-columns: minmax(0, 1fr) auto; grid-template-rows: auto; grid-template-areas: "cap cap" "info info" "plat price" "foot foot"; column-gap: 12px; padding: 12px; }
  .cart-item .cap { grid-area: cap; }
  .cart-item .cap img { width: 100%; height: auto; aspect-ratio: 292 / 136; }
  .item-info { grid-area: info; padding-top: 12px; }
  .item-info .name { white-space: normal; font-size: 18px; line-height: 24px; }
  .item-info .sub { white-space: normal; font-size: 14px; line-height: 20px; }
  .item-plat { grid-area: plat; align-self: center; margin-top: 12px; }
  .item-price { grid-area: price; align-self: center; margin-top: 12px; padding-right: 0; }
  .item-price :deep(.discount_block) { height: 32px; }
  .item-foot { grid-area: foot; margin-top: 12px; }
  .gift-btn { height: 36px; font-size: 14px; }
  .links { font-size: 14px; }
  .gift-note { grid-area: foot; }
  .card-progress { margin-top: 16px; }
  .cart-buttons { flex-wrap: wrap; gap: 12px; }
  .cart-buttons .btn-grey, .cart-buttons .btn-blue { flex: 1 1 40%; height: 44px; font-size: 14px; }
  .remove-all { flex-basis: 100%; margin-left: 0; text-align: center; padding: 6px 0; font-size: 14px; }
  .rec-title { margin-top: 32px; }
  .rec-grid { grid-template-columns: 1fr 1fr; gap: 12px; }
  .rec-grid > :last-child:nth-child(odd) { grid-column: 1 / -1; width: calc(50% - 6px); }
  .row.region { height: auto; gap: 12px; }
  .row.region label { font-size: 15px; }
  .sel-wrap select { height: 40px; width: 180px; font-size: 15px; }
  .row.total { margin-top: 16px; font-size: 15px; }
  .row.total strong { font-size: 20px; }
  .tax { font-size: 13px; }
  .summary-box { padding: 16px; }
  .summary-box .btn-blue { height: 44px; font-size: 16px; margin-top: 16px; }
  .license-box { order: 7; margin-top: 0; font-size: 14px; line-height: 22px; }
}
</style>
