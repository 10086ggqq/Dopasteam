<template>
  <div class="home" v-if="data">
    <!-- 顶部轮播：精选游戏 -->
    <section class="hero" @mouseenter="hover = true" @mouseleave="hover = false">
      <transition-group name="hero-fade">
        <div class="hero-bg" v-for="g in [bgGame]" :key="g.id" :style="{ backgroundImage: `url(${gameImg(g, 'library_hero.jpg')})` }"></div>
      </transition-group>
      <div class="hero-shade"></div>

      <div class="hero-info">
        <router-link :to="`/app/${current.id}`">
          <img class="hero-logo" :src="gameImg(current, 'logo.png')" :alt="current.name" />
        </router-link>
        <div class="hero_tags_ctn">
          <span v-for="t in tagsOf(current).slice(0, 3)" :key="t" class="hero_tag">{{ t }}</span>
        </div>
        <p class="hero-desc">{{ current.shortDesc }}</p>
        <div class="hero-buy">
          <PriceBlock :game="current" large />
          <router-link class="btn btn_green_steamui btn_medium hero-btn" :to="`/app/${current.id}`"><span>了解更多</span></router-link>
        </div>
      </div>

      <button class="hero-arrow left" type="button" aria-label="上一个" @click="step(-1)">
        <svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M15 5 8 12l7 7"/></svg>
      </button>
      <button class="hero-arrow right" type="button" aria-label="下一个" @click="step(1)">
        <svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="currentColor" stroke-width="2.5"><path d="m9 5 7 7-7 7"/></svg>
      </button>

      <div class="hero-cards">
        <router-link v-for="g in nextThree" :key="g.id" class="hero-card" :to="`/app/${g.id}`">
          <img :src="gameImg(g, 'header.jpg')" :alt="g.name" />
          <PriceBlock :game="g" />
        </router-link>
      </div>
      <div class="dots">
        <span v-for="(g, i) in featured" :key="g.id" class="dot" :class="{ active: i === index }" @click="index = i"></span>
      </div>

      <!-- 手机端：竖版胶囊横向滑动（参照 Steam 手机版首页） -->
      <div ref="heroMRef" v-h-scroll class="hero-m h-scroll" @scroll.passive="onHeroScroll">
        <router-link v-for="g in featured" :key="g.id" class="hero-m-card" :to="`/app/${g.id}`">
          <img :src="gameImg(g, 'library_600x900.jpg')" :alt="g.name" loading="lazy" />
          <div class="m-price"><PriceBlock :game="g" /></div>
        </router-link>
      </div>
      <div ref="heroMTrackRef" class="hero-m-track" role="presentation" aria-label="轮播滑动进度" @pointerdown="onHeroTrackDown">
        <div class="thumb" :style="heroThumbStyle"></div>
      </div>
    </section>

    <div class="home-section">
      <!-- 5 折或更低 -->
      <ShelfCarousel title="5 折或更低" subtitle="经典中的经典，折扣加上折扣" :items="data.deepDiscount" :see-all-to="{ path: '/search', query: { discount: 1, sort: 'discount' } }" />

      <!-- 活动横幅 -->
      <div class="banners">
        <div class="banner awards">
          <div class="text">
            <div class="small">投票参与 2026 年</div>
            <div class="big">STEAM 大奖</div>
          </div>
          <a class="btn btnv6_lightblue_blue btn_small banner-btn" href="javascript:void(0)"><span>马上投票</span></a>
        </div>
        <div class="banner recap">
          <div class="text">
            <div class="small">您在 STEAM 上的这一年</div>
            <div class="big">2026 年 Steam 回顾</div>
          </div>
          <a class="btn btn_green_steamui btn_small banner-btn" href="javascript:void(0)"><span>查看您的回顾</span></a>
        </div>
      </div>

      <!-- 为您推荐的特惠 -->
      <div class="home-title-row">
        <h2 class="home_section_title">为您推荐的特惠</h2>
        <router-link class="btn btnv6_white_transparent btn_small btn_medium see-all" :to="{ path: '/search', query: { discount: 1 } }"><span>探索更多特惠</span></router-link>
      </div>
      <div class="capsule-grid">
        <CapsuleCard v-for="g in specials.slice(0, 8)" :key="g.id" :game="g" />
      </div>

      <!-- 探索队列 -->
      <div class="discover">
        <div class="discover-text">
          <h2>浏览您的探索队列</h2>
          <p v-if="!store.loggedIn">登录以探索热销游戏、新游戏和推荐游戏。</p>
          <p v-else>根据您玩过的游戏，为您推荐下一个喜欢的游戏。</p>
        </div>
        <router-link v-if="!store.loggedIn" class="discover-btn" :to="{ path: '/login', query: { redirect: '/' } }">登录</router-link>
        <router-link v-else class="discover-btn" :to="{ path: '/search', query: { sort: 'release' } }">开始探索</router-link>
      </div>

      <!-- 为您推荐的更多特惠 -->
      <div class="home-title-row">
        <h2 class="home_section_title">为您推荐的更多特惠</h2>
      </div>
      <div class="capsule-grid">
        <CapsuleCard v-for="g in moreSpecials" :key="g.id" :game="g" />
      </div>

      <!-- 按类别精选 -->
      <div class="category-row">
        <CategoryPanel v-for="p in categoryPanels" :key="p.title" :title="p.title" :items="p.items" :more-to="p.to" />
      </div>

      <!-- 榜单标签页 -->
      <section class="home-tabs">
        <div v-h-scroll class="home_tabs_row_ctn h-scroll">
          <a v-for="t in tabDefs" :key="t.key" class="home_tab_button" :class="{ active: tab === t.key }" href="javascript:void(0)" @click="tab = t.key">{{ t.label }}</a>
          <div class="controls">
            <label><input v-model="includeFree" type="checkbox" /> 包括免费玩项目</label>
            <span class="info" title="控制免费游戏是否出现在此列表中">i</span>
          </div>
        </div>

        <div class="tab-body">
          <div class="tab-list">
            <div v-for="g in tabList" :key="g.id" class="tab-row" :class="{ active: g.id === activeRow?.id }" @mouseenter="activeRow = g" @click="go(g)">
              <div class="tab-info">
                <div class="name">{{ g.name }}</div>
                <div class="tags">{{ tagsOf(g).slice(0, 5).join(', ') }}</div>
                <div class="date">发行于: {{ g.releaseDate }}</div>
              </div>
              <div class="tab-price"><PriceBlock :game="g" /></div>
            </div>
          </div>

          <router-link v-if="activeRow" class="tab-preview" :to="`/app/${activeRow.id}`">
            <img :src="gameImg(activeRow, 'header.jpg')" :alt="activeRow.name" />
            <div class="name">{{ activeRow.name }}</div>
            <div class="review"><span class="label">简体中文评测</span> &nbsp; <span class="score">{{ activeRow.reviewDesc }}</span> <span class="count">({{ formatCount(activeRow.reviewTotal) }})</span></div>
            <div class="tags overflow">
              <span v-for="t in tagsOf(activeRow).slice(0, 8)" :key="t" class="app_tag">{{ t }}</span>
              <span class="app_tag add">+</span>
            </div>
          </router-link>
        </div>
      </section>
    </div>
  </div>
  <div v-else class="loading">加载中...</div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, splitCsv, formatCount } from '../utils/format'
import PriceBlock from '../components/PriceBlock.vue'
import CapsuleCard from '../components/CapsuleCard.vue'
import ShelfCarousel from '../components/ShelfCarousel.vue'
import CategoryPanel from '../components/CategoryPanel.vue'
import { useIsMobile } from '../composables/useMobile'

const store = useUserStore()
const router = useRouter()
const isMobile = useIsMobile()
const data = ref(null)
const index = ref(0)
const hover = ref(false)
const tab = ref('new')
const includeFree = ref(true)
const activeRow = ref(null)

const featured = computed(() => data.value?.featured || [])
const current = computed(() => featured.value[index.value] || {})
// 手机端的轮播背景固定为第一款，由用户手动横滑浏览
const bgGame = computed(() => (isMobile.value ? featured.value[0] || {} : current.value))
const nextThree = computed(() => [1, 2, 3].map((n) => featured.value[(index.value + n) % featured.value.length]).filter(Boolean))
const specials = computed(() => data.value?.specials || [])
const moreSpecials = computed(() => {
  const rest = specials.value.slice(8)
  const extra = (data.value?.topSellers || []).filter((g) => g.discount && !specials.value.some((s) => s.id === g.id))
  return rest.concat(extra).slice(0, 8)
})

const categoryPanels = computed(() => [
  { title: '角色扮演', items: data.value?.rpg || [], to: { path: '/search', query: { genre: '角色扮演' } } },
  { title: '策略', items: data.value?.strategy || [], to: { path: '/search', query: { genre: '策略' } } },
  { title: '动作', items: data.value?.action || [], to: { path: '/search', query: { genre: '动作' } } },
  { title: '冒险', items: data.value?.adventure || [], to: { path: '/search', query: { genre: '冒险' } } },
])

const tabDefs = [
  { key: 'new', label: '热门新品', list: () => data.value?.newTrending || [] },
  { key: 'top', label: '热销商品', list: () => data.value?.topSellers || [] },
  { key: 'soon', label: '热门即将推出', list: () => (data.value?.comingSoon?.length ? data.value.comingSoon : data.value?.newTrending || []) },
  { key: 'free', label: '人气蹿升的免费游戏', list: () => data.value?.freeGames || [] },
]
const tabList = computed(() => {
  const def = tabDefs.find((t) => t.key === tab.value)
  let list = def ? def.list() : []
  if (!includeFree.value) list = list.filter((g) => !g.isFree)
  return list.slice(0, 10)
})

watch(tabList, (l) => { if (l.length && !l.some((g) => g.id === activeRow.value?.id)) activeRow.value = l[0] }, { immediate: true })

function step(n) { index.value = (index.value + n + featured.value.length) % featured.value.length }
function go(g) { router.push(`/app/${g.id}`) }
const tagsOf = (g) => splitCsv(g?.tags)

// 手机端竖版轮播下方的滑动进度条
const heroMRef = ref(null)
const heroMTrackRef = ref(null)
const heroRatio = ref(1)
const heroLeft = ref(0)
const heroThumbStyle = computed(() => {
  const w = Math.max(15, heroRatio.value * 100)
  const l = Math.min(100 - w, Math.max(0, heroLeft.value))
  return { width: w + '%', left: l + '%' }
})
function measureHero() {
  const el = heroMRef.value
  if (!el || !el.scrollWidth) return
  heroRatio.value = Math.min(1, el.clientWidth / el.scrollWidth)
  const maxScroll = el.scrollWidth - el.clientWidth
  heroLeft.value = maxScroll > 0 ? (el.scrollLeft / maxScroll) * (100 - heroRatio.value * 100) : 0
}
function onHeroScroll() { measureHero() }
// 进度条支持点击跳转与按住拖动
function onHeroTrackDown(e) {
  const track = heroMTrackRef.value
  const el = heroMRef.value
  if (!track || !el) return
  e.preventDefault()
  const move = (clientX) => {
    const r = track.getBoundingClientRect()
    const ratio = Math.min(1, Math.max(0, (clientX - r.left) / r.width))
    el.scrollLeft = ratio * (el.scrollWidth - el.clientWidth)
    measureHero()
  }
  move(e.clientX)
  const onMove = (ev) => { if (ev.pointerType === 'mouse' && ev.buttons === 0) return onUp(); move(ev.clientX) }
  const onUp = () => {
    window.removeEventListener('pointermove', onMove)
    window.removeEventListener('pointerup', onUp)
    window.removeEventListener('pointercancel', onUp)
  }
  window.addEventListener('pointermove', onMove)
  window.addEventListener('pointerup', onUp)
  window.addEventListener('pointercancel', onUp)
}
let heroRo = null

let timer = null
onMounted(async () => {
  const res = await api.home()
  if (res.code === 200) data.value = res.data
  timer = setInterval(() => { if (!hover.value && !isMobile.value) step(1) }, 7000)
  setTimeout(measureHero, 300)
  if (typeof ResizeObserver !== 'undefined') { heroRo = new ResizeObserver(measureHero); if (heroMRef.value) heroRo.observe(heroMRef.value) }
})
onBeforeUnmount(() => { clearInterval(timer); if (heroRo) heroRo.disconnect() })
</script>

<style scoped>
.home { padding-top: 0; }
.home-section { width: var(--page-width); max-width: 100%; margin: 0 auto; padding: 24px 0 0; }
.loading { padding: 60px; text-align: center; color: var(--text-dim); }

/* ---------- 轮播 ---------- */
.hero { position: relative; height: 600px; background: #000; overflow: hidden; }
.hero-bg { position: absolute; inset: 0; background-size: cover; background-position: center 30%; background-repeat: no-repeat; }
.hero-shade { position: absolute; inset: 0; background: linear-gradient(to bottom, rgba(0,0,0,.12) 0%, rgba(0,0,0,0) 35%, rgba(0,0,0,0) 50%, rgba(27,40,56,.95) 100%),
  linear-gradient(to right, rgba(0,0,0,.5) 0%, rgba(0,0,0,0) 55%); }
.hero-fade-enter-active, .hero-fade-leave-active { transition: opacity .6s; }
.hero-fade-enter-from, .hero-fade-leave-to { opacity: 0; }
.hero-info { position: absolute; left: 50%; bottom: 272px; width: var(--page-width); max-width: 100%; margin-left: calc(var(--page-width) / -2); padding: 0 16px; color: #fff; }
.hero-logo { max-width: 340px; max-height: 120px; width: auto; height: auto; object-fit: contain; object-position: left bottom;
  filter: drop-shadow(0 2px 6px rgba(0,0,0,.6)); margin-bottom: 12px; }
.hero_tags_ctn { display: flex; flex-wrap: wrap; gap: 5px; margin-bottom: 12px; }
.hero_tag { background: rgba(75,104,162,.8); color: rgba(255,255,255,.8); border-radius: 3px; padding: 3px 5px; font-size: 12px; line-height: 18px; }
.hero-desc { font-size: 15px; line-height: 22px; max-width: 560px; text-shadow: 0 1px 4px rgba(0,0,0,.8); margin-bottom: 14px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.hero-buy { display: flex; align-items: center; gap: 12px; }
.hero-buy :deep(.discount_block) { height: 32px; }
.hero-btn { text-shadow: 1px 1px 0 rgba(0,0,0,.3); }

.hero-arrow { position: absolute; top: 210px; width: 80px; height: 180px; border: 0; background: rgba(0,0,0,.45); color: #fff; display: flex;
  align-items: center; justify-content: center; cursor: pointer; opacity: .85; z-index: 2; }
.hero-arrow:hover { opacity: 1; background: rgba(0,0,0,.65); }
.hero-arrow.left { left: 0; }
.hero-arrow.right { right: 0; }

.hero-cards { position: absolute; left: 50%; bottom: 30px; width: 1200px; max-width: 100%; margin-left: -600px; padding: 0 16px; display: grid;
  grid-template-columns: repeat(3, 1fr); gap: 12px; }
.hero-card { display: block; text-decoration: none; }
.hero-card img { width: 100%; aspect-ratio: 381 / 219; object-fit: cover; display: block; background: #000; }
.hero-card :deep(.discount_block) { height: 28px; width: 100%; }
.hero-card:hover img { filter: brightness(1.12); }

.dots { position: absolute; bottom: 11px; left: 0; right: 0; display: flex; justify-content: center; gap: 7px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: rgba(255,255,255,.35); cursor: pointer; }
.dot.active { background: #fff; }

/* ---------- 标题行 / 网格 ---------- */
.home-title-row { display: flex; justify-content: space-between; align-items: center; padding: 10px 0 10px; }
.home_section_title { font-size: 21px; font-weight: 600; color: #fff; line-height: 32px; }
.see-all > span { font-size: 13px; font-weight: 500; line-height: 20px; }
.capsule-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px 11px; margin-bottom: 28px; }

/* ---------- 活动横幅 ---------- */
.banners { display: grid; grid-template-columns: 1fr 1fr; gap: 32px; margin: 0 50px 30px; }
.banner { height: 100px; border-radius: 4px; display: flex; align-items: center; justify-content: space-between; padding: 0 24px; color: #fff;
  text-shadow: 1px 1px 2px rgba(0,0,0,.4); }
.banner.awards { background: linear-gradient(90deg, #6b1f3a 0%, #8d2a4b 55%, #3a1d2e 100%); }
.banner.recap { background: linear-gradient(90deg, #1f4d2b 0%, #3b8a45 55%, #163a1f 100%); }
.banner .small { font-size: 13px; font-weight: 600; opacity: .95; }
.banner .big { font-size: 24px; font-weight: 900; text-transform: uppercase; letter-spacing: .5px; }

/* ---------- 探索队列 ---------- */
.discover { height: 150px; background: linear-gradient(77deg, #58306c 0%, #386483 50%, rgba(64,121,153,0) 70%), linear-gradient(90deg, #1b2838 0%, #1b2838 100%);
  border-radius: 4px; padding: 43px 43px; display: flex; flex-direction: column; justify-content: center; margin: 6px 0 30px; color: #fff; }
.discover h2 { font-size: 21px; font-weight: 700; line-height: 28px; }
.discover p { font-size: 14px; line-height: 20px; margin: 4px 0 12px; }
.discover-btn { display: inline-block; width: fit-content; background: #1a9fff; color: #fff; font-size: 14px; line-height: 20px; padding: 5px 18px; border-radius: 2px;
  box-shadow: 0 4px 8px rgba(0,0,0,.25); }
.discover-btn:hover { background: #3db2ff; color: #fff; }

/* ---------- 分类面板 ---------- */
.category-row { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 30px; }

/* ---------- 榜单标签页 ---------- */
.home-tabs { margin-top: 10px; }
.home_tabs_row_ctn { display: flex; align-items: center; gap: 30px; height: 33px; margin-bottom: 8px; }
.home_tab_button { font-size: 20px; font-weight: 500; color: #fff; opacity: .7; line-height: 30px; position: relative; display: block; }
.home_tab_button:hover { opacity: 1; }
.home_tab_button.active { opacity: 1; }
.home_tab_button.active::after { content: ''; position: absolute; left: 0; right: 0; bottom: -3px; height: 2px; background: #fff; }
.controls { margin-left: auto; display: flex; align-items: center; gap: 8px; color: #fff; font-size: 12px; }
.controls input { accent-color: #66c0f4; }
.info { display: inline-flex; width: 14px; height: 14px; border-radius: 50%; border: 1px solid rgba(255,255,255,.6); font-size: 10px; align-items: center; justify-content: center; }

.tab-body { display: grid; grid-template-columns: 1fr 376px; gap: 16px; margin-top: 4px; }
.tab-list { display: flex; flex-direction: column; gap: 4px; }
.tab-row { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 12px; align-items: center; padding: 6px 10px; background: rgba(0,0,0,.35); min-height: 60px; cursor: pointer; }
.tab-row:hover, .tab-row.active { background: rgba(255,255,255,.12); }
.tab-row .name { font-size: 14px; color: #fff; font-weight: 500; line-height: 20px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tab-row .tags { font-size: 12px; color: #8fa8bd; line-height: 17px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tab-row .date { font-size: 11px; color: #556b7d; line-height: 16px; }
.tab-row .discount_block { height: 24px; }
.tab-row .discount_pct, .tab-row .discount_final_price { font-size: 12px; }

.tab-preview { display: block; background: rgba(0,0,0,.35); padding-bottom: 12px; }
.tab-preview img { width: 100%; aspect-ratio: 376 / 176; object-fit: cover; display: block; background: #000; }
.tab-preview .name { font-size: 16px; color: #fff; padding: 10px 10px 4px; font-weight: 500; }
.tab-preview .review { padding: 0 10px; font-size: 13px; color: #798a95; line-height: 18px; }
.tab-preview .review .score { color: #66c0f4; }
.tab-preview .review .count { color: #798a95; }
.tab-preview .tags { padding: 8px 10px 0; overflow: hidden; }
.tab-preview .app_tag.add { background: rgba(103,193,245,.1); }

/* ---------- 手机端（参照 Steam 手机版首页） ---------- */
.hero-m, .hero-m-track { display: none; }
@media (max-width: 900px) {
  .hero { height: auto; padding: 10px 0 14px; }
  .hero-info, .hero-cards, .hero-arrow, .dots { display: none; }
  .hero-shade { background: linear-gradient(to bottom, rgba(0,0,0,.25) 0%, rgba(27,40,56,.65) 100%); }
  /* 竖版胶囊横向自由滚动（不强制吸附，滑到哪停在哪） */
  .hero-m { position: relative; display: flex; gap: 10px; padding: 0 12px; }
  .hero-m-card { position: relative; flex: 0 0 62%; background: #000; }
  .hero-m-card img { width: 100%; aspect-ratio: 2 / 3; object-fit: cover; display: block; }
  .hero-m-card .m-price { position: absolute; left: 0; right: 0; bottom: 0; display: flex; justify-content: flex-end; }
  .hero-m-card :deep(.discount_block) { width: 100%; justify-content: flex-end; height: 32px; }
  /* 下方的滑动进度条（点击或按住拖动可跳转） */
  .hero-m-track { display: block; position: relative; width: 120px; height: 4px; margin: 12px auto 0; background: rgba(255,255,255,.2); border-radius: 4px; cursor: pointer; touch-action: none; }
  .hero-m-track .thumb { position: absolute; top: 0; height: 100%; background: #1a9fff; border-radius: 3px; }

  .home-section { padding-top: 14px; }
  .home-title-row { padding: 6px 0 8px; }
  .home_section_title { font-size: 18px; line-height: 24px; }
  .see-all > span { font-size: 12px; line-height: 18px; }
  .capsule-grid { grid-template-columns: repeat(2, 1fr); gap: 10px 8px; margin-bottom: 20px; }
  .banners { grid-template-columns: 1fr; gap: 10px; margin: 0 0 20px; }
  .banner { height: 84px; padding: 0 16px; }
  .banner .big { font-size: 18px; }
  .discover { height: auto; padding: 24px 20px; margin: 0 0 20px; }
  .discover h2 { font-size: 18px; line-height: 24px; }
  .category-row { grid-template-columns: 1fr; gap: 14px; margin-bottom: 20px; }
  .home-tabs { margin-top: 0; }
  .home_tabs_row_ctn { overflow-y: hidden; gap: 18px; height: auto; padding: 2px 0; scrollbar-width: none; }
  .home_tabs_row_ctn::-webkit-scrollbar { display: none; }
  .home_tab_button { white-space: nowrap; font-size: 16px; line-height: 26px; }
  .controls { display: none; }
  .tab-body { grid-template-columns: 1fr; gap: 10px; }
  .tab-preview { order: -1; }
  .tab-row { min-height: 56px; }
  .tab-row .name { white-space: normal; }
}
</style>
