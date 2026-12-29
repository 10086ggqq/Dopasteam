<template>
  <div class="app-page" v-if="game">
    <div class="app-bg" :style="{ backgroundImage: `url(${gameImg(game, 'library_hero.jpg')})` }"></div>

    <!-- 未登录提示条 -->
    <div v-if="!store.loggedIn" class="notice">
      <div class="notice-inner">
        <router-link class="open-btn" :to="{ path: '/login', query: { redirect: `/app/${game.id}` } }">登录</router-link>
        <div>
          <strong>您尚未登录！</strong><br />
          登录后即可购买此游戏、将其加入愿望单或关注。
        </div>
      </div>
    </div>

    <div class="page">
      <div class="breadcrumb">
        <router-link to="/search">所有游戏</router-link>
        <template v-for="(g, i) in genres" :key="g">
          &nbsp;&gt; <router-link :to="{ path: '/search', query: { genre: g } }">{{ g }}</router-link>
        </template>
        &nbsp;&gt; <span class="muted">{{ game.name }}</span>
      </div>

      <div class="title-row">
        <h1 class="app-name">{{ game.name }}</h1>
        <a class="btn btnv6_blue_hoverfade btn_medium" href="javascript:void(0)"><span>社区中心</span></a>
      </div>

      <div class="app-columns">
        <!-- 左列：截图 -->
        <div class="leftcol">
          <div class="media">
            <img class="main-shot" :src="shots[idx]" :alt="game.name" @click="next" />
            <div class="media-bar">
              <button type="button" class="thumb-arrow" aria-label="上一个" @click="prev">
                <svg viewBox="0 0 12 12" width="12" height="12" fill="currentColor"><path d="M7.6 2.5 4 6l3.6 3.5 1-1L6 6l2.6-2.5-1-1Z"/></svg>
              </button>
              <div class="thumbs h-scroll" v-h-scroll>
                <img v-for="(s, i) in shots" :key="s" :src="s" :class="{ active: i === idx }" @click="idx = i" alt="" />
              </div>
              <button type="button" class="thumb-arrow" aria-label="下一个" @click="next">
                <svg viewBox="0 0 12 12" width="12" height="12" fill="currentColor"><path d="M4.4 2.5 8 6 4.4 9.5l-1-1L6 6 3.4 3.5l1-1Z"/></svg>
              </button>
            </div>
          </div>

          <!-- 购买区 -->
          <div class="game_area_purchase">
            <div class="game_area_purchase_game_wrapper">
              <div class="game_area_purchase_game">
                <div class="game_area_purchase_platform"><PlatformIcons :game="game" /></div>
                <h2>购买 {{ game.name }}</h2>
                <div v-if="game.discount" class="discount_label">特别促销！优惠截至 {{ saleEndDate }}</div>
                <div v-else-if="game.isFree" class="discount_label">免费游玩</div>
                <div class="game_purchase_action">
                  <div class="game_purchase_action_bg">
                    <PriceBlock :game="game" large />
                  </div>
                  <div class="btn_addtocart">
                    <router-link v-if="game.owned" class="btn btnv6_white_transparent btn_medium owned" to="/library"><span>在库中</span></router-link>
                    <router-link v-else-if="game.inCart" class="btn btnv6_white_transparent btn_medium owned" to="/cart"><span>已在购物车中</span></router-link>
                    <a v-else class="btn btn_green_steamui btn_medium" href="javascript:void(0)" @click="addToCart"><span>{{ game.isFree ? '添加至账户' : '添加至购物车' }}</span></a>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 愿望单 / 关注 / 忽略 -->
          <div class="actions-row">
            <template v-if="!store.loggedIn">
              <span class="muted">想要将此项目添加至您的愿望单、关注它或标记为已忽略。<router-link :to="{ path: '/login', query: { redirect: `/app/${game.id}` } }">请先登录</router-link></span>
            </template>
            <template v-else>
              <a v-if="game.inWishlist" class="btn btnv6_white_transparent btn_medium" href="javascript:void(0)" @click="toggleWishlist"><span>✓ 在愿望单中</span></a>
              <a v-else class="btn btn_green_steamui btn_medium" href="javascript:void(0)" @click="toggleWishlist"><span>添加至愿望单</span></a>
              <a class="btn btnv6_grey_black btn_medium follow" href="javascript:void(0)" :class="{ on: followed }" @click="followed = !followed"><span>{{ followed ? '✓ 已关注' : '关注' }}</span></a>
              <a class="btn btnv6_grey_black btn_medium" href="javascript:void(0)" @click="ignore"><span>忽略</span></a>
            </template>
            <button class="share" type="button" aria-label="分享" @click="copyLink">
              <svg viewBox="0 0 16 16" width="16" height="16" fill="currentColor"><path d="M8 1.5 5.5 4h1.8v5.5h1.4V4h1.8L8 1.5ZM3 6.5v7h10v-7h-1.5v5.5h-7V6.5H3Z"/></svg>
            </button>
          </div>

          <!-- 关于这款游戏 -->
          <section class="about">
            <h2>关于这款游戏</h2>
            <div class="game_area_description">{{ game.about }}</div>
          </section>

          <!-- 用户评测 -->
          <section class="reviews">
            <h2>这款游戏的用户评测</h2>
            <div class="review-summary">
              <div class="summary-col">
                <div class="subtitle">最近评测</div>
                <div class="score">{{ game.reviewDesc || '暂无评测' }}</div>
                <div class="count">{{ formatCount(game.reviewTotal) }} 篇用户评测</div>
              </div>
              <div class="summary-col">
                <div class="subtitle">全部评测</div>
                <div class="score">{{ game.reviewDesc || '暂无评测' }}</div>
                <div class="bar"><div class="fill" :style="{ width: percent + '%' }"></div></div>
                <div class="count">{{ percent !== null ? `好评率 ${percent}%` : '' }}</div>
              </div>
              <a class="btn btnv6_white_transparent btn_small review-btn" href="javascript:void(0)"><span>撰写评测</span></a>
            </div>
          </section>
        </div>

        <!-- 右列 -->
        <div class="rightcol">
          <div class="header_image_ctn">
            <img class="game_header_image_full" :src="gameImg(game, 'header.jpg')" :alt="game.name" />
          </div>
          <div class="game_description_snippet">{{ game.shortDesc }}</div>

          <div class="glance_ctn">
            <div class="glance_rows">
              <div class="row"><div class="subtitle column">最近评测：</div><div class="value"><span class="score">{{ game.reviewDesc || '无用户评测' }}</span> <span class="count">({{ formatCount(game.reviewTotal) }})</span></div></div>
              <div class="row"><div class="subtitle column">发行日期：</div><div class="value">{{ game.releaseDate }}</div></div>
              <div class="row"><div class="subtitle column">开发商：</div><div class="value"><a href="javascript:void(0)">{{ game.developer || '未知' }}</a></div></div>
              <div class="row"><div class="subtitle column">发行商：</div><div class="value"><a href="javascript:void(0)">{{ game.publisher || '未知' }}</a></div></div>
            </div>
            <div class="glance_tags_ctn popular_tags_ctn">
              <div class="label">该产品的热门用户自定义标签：</div>
              <div class="glance_tags popular_tags">
                <router-link v-for="t in tags" :key="t" class="app_tag" :to="{ path: '/search', query: { tag: t } }">{{ t }}</router-link>
                <a class="app_tag add_button" href="javascript:void(0)">+</a>
              </div>
            </div>
          </div>

          <!-- 功能列表 -->
          <div class="features">
            <div v-for="c in categories" :key="c" class="feature-row">
              <div class="icon"><svg viewBox="0 0 16 16" width="14" height="14" fill="currentColor"><path d="M6 12.2 2.3 8.5l1.4-1.4L6 9.4l6.3-6.3 1.4 1.4L6 12.2Z"/></svg></div>
              <div class="label">{{ c }}</div>
            </div>
          </div>

          <!-- 语言 -->
          <div class="languages">
            <div class="title">语言</div>
            <table>
              <thead><tr><th></th><th class="checkcol">界面</th><th class="checkcol">完全音频</th><th class="checkcol">字幕</th></tr></thead>
              <tbody>
                <tr><td class="ellipsis">简体中文</td><td class="checkcol">✓</td><td class="checkcol">✓</td><td class="checkcol">✓</td></tr>
                <tr><td class="ellipsis">英语</td><td class="checkcol">✓</td><td class="checkcol">✓</td><td class="checkcol">✓</td></tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <!-- 推荐 -->
      <section class="similar" v-if="similar.length">
        <h2>您可能会喜欢</h2>
        <div class="sim-list">
          <router-link v-for="g in similar" :key="g.id" class="sim-item" :to="`/app/${g.id}`">
            <img :src="gameImg(g, 'capsule_231x87.jpg')" :alt="g.name" />
            <div class="sim-info">
              <div class="name">{{ g.name }}</div>
              <div class="price"><PriceBlock :game="g" /></div>
            </div>
          </router-link>
        </div>
      </section>
    </div>
  </div>
  <div v-else-if="error" class="notfound">
    <h2>抱歉，出错了！</h2>
    <p>{{ error }}</p>
    <router-link class="btn btnv6_lightblue_blue btn_medium" to="/"><span>返回商店</span></router-link>
  </div>
  <div v-else class="loading">加载中...</div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, splitCsv, formatCount, positivePercent } from '../utils/format'
import PriceBlock from '../components/PriceBlock.vue'
import PlatformIcons from '../components/PlatformIcons.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const game = ref(null)
const error = ref('')
const idx = ref(0)
const followed = ref(false)
const similar = ref([])

const genres = computed(() => splitCsv(game.value?.genres))
const tags = computed(() => splitCsv(game.value?.tags))
const categories = computed(() => splitCsv(game.value?.categories))
const percent = computed(() => positivePercent(game.value))
const shots = computed(() => (game.value ? [gameImg(game.value, 'header.jpg'), ...splitCsv(game.value.screenshots).map((s) => `/api/asset/${s}`)] : []))
const saleEndDate = computed(() => {
  const d = new Date()
  d.setDate(d.getDate() + 8)
  return `${d.getFullYear()} 年 ${d.getMonth() + 1} 月 ${d.getDate()} 日`
})

async function load(id) {
  game.value = null
  error.value = ''
  idx.value = 0
  const res = await api.gameDetail(id)
  if (res.code === 200) {
    game.value = res.data
    const r2 = await api.gamePage({ genre: splitCsv(res.data.genres)[0] || '', pageSize: 6, sort: 'reviews' })
    if (r2.code === 200) similar.value = (r2.data.records || []).filter((g) => g.id !== res.data.id).slice(0, 5)
  } else {
    error.value = res.msg || '游戏不存在'
  }
}

function prev() { idx.value = (idx.value - 1 + shots.value.length) % shots.value.length }
function next() { idx.value = (idx.value + 1) % shots.value.length }

async function addToCart() {
  const res = await api.cartAdd(game.value.id)
  if (res.code === 200) {
    if (res.data === false) {
      router.push('/cart')
      return
    }
    game.value.inCart = true
    await store.fetchMe()
    router.push('/cart')
  } else {
    alert(res.msg)
  }
}

async function toggleWishlist() {
  const g = game.value
  const res = g.inWishlist ? await api.wishlistRemove(g.id) : await api.wishlistAdd(g.id)
  if (res.code === 200) {
    g.inWishlist = !g.inWishlist
    await store.fetchMe()
  } else {
    alert(res.msg)
  }
}

function ignore() {
  if (confirm('确定要忽略此游戏吗？')) router.push('/')
}

async function copyLink() {
  try { await navigator.clipboard.writeText(window.location.href); alert('链接已复制到剪贴板') } catch (e) { alert(window.location.href) }
}

watch(() => route.params.id, (id) => { if (id) load(id) })
onMounted(() => load(route.params.id))
</script>

<style scoped>
.app-page { position: relative; padding-bottom: 20px; overflow: hidden; }
.app-bg { position: absolute; left: 0; right: 0; top: 0; height: 640px; background-size: cover; background-position: center top; opacity: .55;
  -webkit-mask-image: linear-gradient(to bottom, #000 0%, rgba(0,0,0,.6) 50%, transparent 100%); mask-image: linear-gradient(to bottom, #000 0%, rgba(0,0,0,.6) 50%, transparent 100%); pointer-events: none; }
/* 与头部同为 1200px 基准：左列自适应（约 788px）+ 右列 376px，右边缘与头部对齐 */
.page { position: relative; width: var(--page-width); max-width: 100%; margin: 0 auto; }
.loading, .notfound { padding: 80px 20px; text-align: center; color: var(--text-dim); }
.notfound h2 { font-size: 24px; color: #fff; margin-bottom: 10px; }

.notice { background: #4f94c7; color: #fff; position: relative; }
.notice-inner { width: var(--page-width); max-width: 100%; margin: 0 auto; padding: 14px 0; display: flex; align-items: center; gap: 16px; font-size: 14px; line-height: 20px; }
.notice strong { font-size: 15px; }
.open-btn { background: rgba(255,255,255,.85); color: #1b2838; font-size: 14px; padding: 6px 14px; border-radius: 3px; white-space: nowrap; }
.open-btn:hover { background: #fff; color: #1b2838; }

.breadcrumb { color: #8f98a0; font-size: 12px; line-height: 16px; padding: 14px 0 6px; }
.breadcrumb a { color: #8f98a0; }
.breadcrumb a:hover { color: #fff; }
.breadcrumb .muted { color: #8f98a0; }

.title-row { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 10px; }
.app-name { font-size: 24px; line-height: 30px; color: #fff; font-weight: 500; text-shadow: 0 1px 4px rgba(0,0,0,.5); }

.app-columns { display: grid; grid-template-columns: minmax(0, 1fr) 376px; gap: 36px; }

/* 媒体 */
.media { background: #000; }
.main-shot { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; display: block; cursor: pointer; }
.media-bar { display: flex; align-items: center; gap: 6px; padding: 6px 8px; background: #000; }
.thumb-arrow { width: 28px; height: 28px; background: rgba(255,255,255,.15); border: 0; color: #fff; display: flex; align-items: center; justify-content: center; cursor: pointer; border-radius: 2px; }
.thumb-arrow:hover { background: rgba(255,255,255,.35); }
.thumbs { flex: 1; display: flex; gap: 6px; overflow: hidden; }
.thumbs img { width: 116px; height: 69px; object-fit: cover; cursor: pointer; opacity: .6; border: 2px solid transparent; }
.thumbs img.active { opacity: 1; border-color: #fff; }

/* 购买区 */
.game_area_purchase { margin-top: 16px; }
.game_area_purchase_game { position: relative; padding: 16px 16px 26px; border-radius: 4px;
  background: linear-gradient(-60deg, rgba(226,244,255,.3) 5%, rgba(84,107,115,.3) 95%); }
.game_area_purchase_game h2 { font-size: 21px; line-height: 23px; color: #fff; font-weight: 400; }
.game_area_purchase_platform { position: absolute; right: 16px; top: 16px; }
.game_area_purchase_platform :deep(.pico) { margin-left: 2px; }
.discount_label { color: #67c1f5; font-size: 13px; line-height: 18px; }
.game_purchase_action { display: flex; justify-content: flex-end; align-items: center; gap: 12px; margin-top: 8px; min-height: 40px; }
.game_purchase_action_bg :deep(.discount_block) { height: 32px; }
.btn_addtocart a { display: inline-block; }
.owned > span { font-weight: 500; }

.actions-row { display: flex; align-items: center; gap: 8px; margin-top: 8px; background: rgba(0,0,0,.2); padding: 8px 10px; min-height: 50px; }
.actions-row .muted { color: var(--text); font-size: 13px; }
.follow.on { background: rgba(103,193,245,.3); }
.share { margin-left: auto; width: 32px; height: 32px; border: 0; background: rgba(103,193,245,.2); color: #67c1f5; border-radius: 2px; cursor: pointer; display: flex; align-items: center; justify-content: center; }
.share:hover { background: #67c1f5; color: #fff; }

.about, .reviews { margin-top: 28px; }
.about h2, .reviews h2 { font-size: 16px; color: #fff; font-weight: 500; line-height: 19px; text-transform: uppercase; letter-spacing: .5px; margin-bottom: 10px; }
.game_area_description { color: #acb2b8; font-size: 14px; line-height: 21px; white-space: pre-wrap; word-break: break-word; }

.review-summary { display: flex; align-items: flex-end; gap: 48px; background: rgba(0,0,0,.2); padding: 16px; }
.summary-col .subtitle { font-size: 11px; text-transform: uppercase; color: #798a95; line-height: 18px; }
.summary-col .score { font-size: 16px; color: #66c0f4; line-height: 22px; }
.summary-col .count { font-size: 12px; color: #8f98a0; line-height: 18px; }
.bar { width: 200px; height: 6px; background: #8b929a; margin: 6px 0; border-radius: 2px; overflow: hidden; }
.fill { height: 100%; background: #66c0f4; }
.review-btn { margin-left: auto; }

/* 右列 */
.header_image_ctn { margin-bottom: 12px; }
.game_header_image_full { width: 100%; aspect-ratio: 460 / 215; object-fit: cover; display: block; }
.game_description_snippet { font-size: 14px; line-height: 19px; color: #c6d4df; padding-right: 16px; margin-bottom: 16px; }
.row { display: flex; margin-bottom: 6px; }
.subtitle.column { width: 140px; flex: none; font-size: 11px; text-transform: uppercase; color: #798a95; line-height: 18px; }
.row .value { font-size: 12px; line-height: 18px; color: #c6d4df; }
.row .value a { color: #67c1f5; }
.row .score { color: #66c0f4; }
.row .count { color: #798a95; }
.glance_tags_ctn { margin-top: 10px; }
.glance_tags_ctn .label { font-size: 12px; color: #c6d4df; line-height: 18px; margin-bottom: 6px; }
.glance_tags { overflow: hidden; }

.features { margin-top: 20px; }
.feature-row { display: flex; align-items: stretch; background: rgba(0,0,0,.2); margin-bottom: 2px; }
.feature-row .icon { width: 38px; display: flex; align-items: center; justify-content: center; color: #fff; }
.feature-row .label { flex: 1; color: #66c0f4; font-size: 12px; padding: 6px 8px 6px 0; background: rgba(103,193,245,.1); border-radius: 1px; margin: 0 8px 0 0; }

.languages { margin-top: 20px; background: rgba(0,0,0,.2); padding: 12px; }
.languages .title { font-size: 14px; color: #fff; margin-bottom: 8px; }
.languages table { width: 100%; border-collapse: collapse; }
.languages th { font-size: 12px; font-weight: 400; color: #b0aeac; text-align: center; padding: 2px 0; }
.languages td { font-size: 12px; color: #8f98a0; padding: 3px 0; }
.languages .checkcol { text-align: center; color: #66c0f4; }

/* 推荐 */
.similar { margin-top: 36px; }
.similar h2 { font-size: 16px; color: #fff; font-weight: 500; margin-bottom: 12px; }
.sim-list { display: grid; grid-template-columns: repeat(5, 1fr); gap: 14px; }
.sim-item { display: block; }
.sim-item img { width: 100%; aspect-ratio: 231 / 87; object-fit: cover; display: block; background: #000; }
.sim-item:hover img { filter: brightness(1.15); }
.sim-item .name { font-size: 12px; color: #fff; margin-top: 5px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.sim-item .price { margin-top: 3px; }
.sim-item :deep(.discount_block) { height: 22px; width: 100%; }
.sim-item :deep(.discount_pct), .sim-item :deep(.discount_final_price) { font-size: 11px; }

/* ---------- 手机端：单列，购买区按钮通栏 ---------- */
@media (max-width: 900px) {
  .page { padding: 0 12px; }
  .notice-inner { padding: 14px 12px; }
  .notice-inner { flex-direction: column; align-items: flex-start; gap: 10px; }
  .title-row { flex-direction: column; align-items: stretch; gap: 10px; }
  .app-name { font-size: 20px; line-height: 26px; }
  .title-row .btn, .title-row .btn > span { width: 100%; }
  .app-columns { grid-template-columns: minmax(0, 1fr); gap: 0; }
  /* 手机上顶部已有截图，不再重复显示头部图 */
  .header_image_ctn { display: none; }
  .thumbs { overflow-y: hidden; }
  .thumbs::-webkit-scrollbar { display: none; }
  .thumbs img { flex: none; width: 104px; height: 58px; }
  .game_area_purchase_game { padding: 14px 12px 16px; }
  .game_area_purchase_game h2 { font-size: 18px; line-height: 22px; padding-right: 56px; }
  .game_purchase_action { flex-wrap: wrap; justify-content: space-between; gap: 10px; margin-top: 14px; }
  .btn_addtocart { flex: 1 1 100%; }
  .btn_addtocart a, .btn_addtocart a > span { width: 100%; }
  .btn_addtocart a > span { line-height: 40px; font-size: 15px; }
  .actions-row { flex-wrap: wrap; gap: 8px; padding: 10px 12px; }
  .actions-row .btn > span { padding: 0 12px; }
  .share { margin-left: 0; }
  .game_area_description { font-size: 14px; line-height: 22px; }
  .review-summary { flex-wrap: wrap; gap: 20px; padding: 14px 12px; }
  .bar { width: 100%; }
  .review-btn { margin-left: 0; width: 100%; }
  .review-btn > span { width: 100%; }
  .game_description_snippet { font-size: 14px; line-height: 21px; padding: 14px 0 0; }
  .glance_ctn { margin-top: 14px; }
  .sim-list { grid-template-columns: repeat(2, 1fr); gap: 10px; }
  .sim-item :deep(.discount_block) { height: 26px; }
}
</style>
