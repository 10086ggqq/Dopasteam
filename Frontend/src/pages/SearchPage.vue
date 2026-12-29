<template>
  <div class="search-page">
    <div class="page_content">
      <div class="search-header">
        <div class="left">
          <span v-if="query.term" class="searchedForTerm">{{ query.term }}</span>
          <span class="result-count">{{ total }} 个结果符合您的搜索</span>
        </div>
        <div class="right">
          <label class="sort-label">排序方式：</label>
          <select v-model="sort" class="sort-select">
            <option value="">按相关度排序</option>
            <option value="price_asc">价格：从低到高</option>
            <option value="price_desc">价格：从高到低</option>
            <option value="release">发行日期：从新到旧</option>
            <option value="reviews">评测数量：从多到少</option>
            <option value="discount">折扣：从高到低</option>
          </select>
        </div>
      </div>

      <!-- 手机端：筛选条件折叠 -->
      <button v-if="isMobile" type="button" class="filter-toggle" :aria-expanded="filtersOpen" @click="filtersOpen = !filtersOpen">
        筛选条件
        <svg :class="{ up: filtersOpen }" viewBox="0 0 12 12" width="12" height="12" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
      </button>

      <div class="search-layout">
        <aside v-show="!isMobile || filtersOpen" class="filters">
          <h3>按类型查看</h3>
          <a href="javascript:void(0)" :class="{ on: !query.genre }" @click="setGenre('')">所有类型</a>
          <a v-for="g in genres" :key="g" href="javascript:void(0)" :class="{ on: query.genre === g }" @click="setGenre(g)">{{ g }}</a>

          <h3>按价格</h3>
          <a href="javascript:void(0)" :class="{ on: query.free === '1' }" @click="toggle('free')">免费游玩</a>
          <a href="javascript:void(0)" :class="{ on: query.discount === '1' }" @click="toggle('discount')">仅显示特惠</a>

          <h3>热门标签</h3>
          <div class="tag-cloud">
            <a v-for="t in tags.slice(0, 24)" :key="t" class="app_tag" :class="{ on: query.tag === t }" href="javascript:void(0)" @click="setTag(t)">{{ t }}</a>
          </div>
        </aside>

        <div class="results">
          <div v-if="loading" class="tip">加载中...</div>
          <div v-else-if="!records.length" class="tip">没有符合条件的结果，换个关键字试试。</div>
          <div v-else class="result-grid">
            <div v-for="g in records" :key="g.id" class="result-row">
              <router-link :to="`/app/${g.id}`"><img :src="gameImg(g, 'header_292x136.jpg')" :alt="g.name" loading="lazy" /></router-link>
              <router-link class="name" :to="`/app/${g.id}`">{{ g.name }}</router-link>
              <div class="meta">
                <div v-if="g.reviewTotal" class="review" :title="g.reviewDesc">{{ g.reviewDesc }} <span class="count">({{ formatCount(g.reviewTotal) }})</span></div>
                <div class="tags">{{ splitCsv(g.tags).slice(0, 3).join(', ') }}</div>
              </div>
              <div class="bottom">
                <PlatformIcons :game="g" />
                <PriceBlock :game="g" />
              </div>
            </div>
          </div>

          <div v-if="pages > 1" class="pageLinks">
            <a class="pagebtn" :class="{ disabled: pageNum <= 1 }" href="javascript:void(0)" @click="go(pageNum - 1)">&lt;</a>
            <a v-for="p in pageList" :key="p" class="pagebtn" :class="{ current: p === pageNum }" href="javascript:void(0)" @click="go(p)">{{ p }}</a>
            <a class="pagebtn" :class="{ disabled: pageNum >= pages }" href="javascript:void(0)" @click="go(pageNum + 1)">&gt;</a>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import { gameImg, splitCsv, formatCount } from '../utils/format'
import PriceBlock from '../components/PriceBlock.vue'
import PlatformIcons from '../components/PlatformIcons.vue'
import { useIsMobile } from '../composables/useMobile'

const route = useRoute()
const router = useRouter()
const isMobile = useIsMobile()
const filtersOpen = ref(false)
const records = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 20
const loading = ref(true)
const genres = ref([])
const tags = ref([])

const query = computed(() => ({ term: route.query.term || '', genre: route.query.genre || '', tag: route.query.tag || '', discount: route.query.discount || '', free: route.query.free || '', sort: route.query.sort || '' }))
const sort = computed({ get: () => query.value.sort, set: (v) => patch({ sort: v, p: null }) })
const pages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))
const pageList = computed(() => {
  const out = []
  for (let p = 1; p <= pages.value; p++) if (p <= 3 || Math.abs(p - pageNum.value) <= 2 || p >= pages.value - 1) out.push(p)
  return [...new Set(out)]
})

function patch(kv) { router.push({ path: '/search', query: { ...route.query, ...kv } }) }
function setGenre(g) { patch({ genre: g || null, p: null }) }
function setTag(t) { patch({ tag: query.value.tag === t ? null : t, p: null }) }
function toggle(k) { patch({ [k]: query.value[k] ? null : '1', p: null }) }
function go(p) { if (p >= 1 && p <= pages.value) { patch({ p }); window.scrollTo(0, 0) } }

async function load() {
  loading.value = true
  pageNum.value = Number(route.query.p || 1)
  const q = query.value
  const res = await api.gamePage({ pageNum: pageNum.value, pageSize, keyword: q.term, genre: q.genre, tag: q.tag, sort: q.sort, discountOnly: q.discount ? 1 : 0, freeOnly: q.free ? 1 : 0 })
  if (res.code === 200) { records.value = res.data.records || []; total.value = Number(res.data.total || 0) }
  loading.value = false
}

watch(() => route.fullPath, load)
onMounted(async () => {
  load()
  const f = await api.filters()
  if (f.code === 200) { genres.value = f.data.genres; tags.value = f.data.tags }
})
</script>

<style scoped>
.search-page { min-height: 500px; padding-bottom: 40px; }
.page_content { width: var(--page-width); max-width: 100%; margin: 0 auto; padding: 0 16px; }
.search-header { display: flex; justify-content: space-between; align-items: center; padding: 14px 0 10px; border-bottom: 1px solid rgba(255,255,255,.15); margin-bottom: 12px; }
.left { display: flex; align-items: center; gap: 6px; }
.searchedForTerm { min-height: 20px; line-height: 20px; padding: 4px 8px; background: #68932f; border: 2px solid #68932f; border-radius: 2px; color: #d2ff96; font-size: 14px; margin-right: 5px; }
.searchedForTerm:hover { background: #8ac33e; border-color: #8ac33e; }
.result-count { font-size: 14px; color: #c6d4df; }
.sort-label { font-size: 12px; color: #8f98a0; margin-right: 6px; }
.sort-select { background: #3d4450; color: #fff; border: 1px solid #000; border-radius: 2px; font-size: 12px; height: 24px; padding: 0 6px; font-family: var(--font); outline: none; }

.search-layout { display: grid; grid-template-columns: 220px 1fr; gap: 16px; }
.filters h3 { font-size: 13px; color: #fff; font-weight: 500; margin: 14px 0 6px; text-transform: uppercase; letter-spacing: .5px; }
.filters h3:first-child { margin-top: 0; }
.filters > a { display: block; font-size: 12px; color: #c6d4df; padding: 3px 0 3px 8px; line-height: 17px; border-left: 2px solid transparent; }
.filters > a:hover { color: #fff; background: rgba(255,255,255,.06); }
.filters > a.on { color: #67c1f5; border-left-color: #67c1f5; }
.tag-cloud { overflow: hidden; }

.tip { padding: 60px; text-align: center; color: var(--text-dim); font-size: 14px; }
.result-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px 12px; }
.result-row { display: flex; flex-direction: column; background: rgba(0,0,0,.25); }
.result-row img { width: 100%; aspect-ratio: 292 / 136; object-fit: cover; display: block; background: #000; }
.result-row:hover img { filter: brightness(1.12); }
.result-row .name { font-size: 14px; color: #67c1f5; padding: 6px 8px 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.result-row .meta { padding: 0 8px; flex: 1; }
.review { font-size: 12px; color: #66c0f4; line-height: 17px; }
.review .count { color: #798a95; }
.tags { font-size: 12px; color: #8f98a0; line-height: 17px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.bottom { display: flex; justify-content: space-between; align-items: center; padding: 4px 8px 8px; }
.bottom :deep(.discount_block) { height: 24px; }
.bottom :deep(.discount_pct), .bottom :deep(.discount_final_price) { font-size: 12px; }

.pageLinks { display: flex; justify-content: center; gap: 4px; margin-top: 20px; }
.pagebtn { padding: 0 16px; display: inline-block; border-radius: 3px; background: #ffffff20; color: #fff; font-size: 13px; line-height: 26px; }
.pagebtn:hover, .pagebtn.current { background: #66c0f4; color: #fff; }
.pagebtn.disabled { opacity: .2; cursor: default; pointer-events: none; }

/* ---------- 手机端 ---------- */
@media (max-width: 900px) {
  .page_content { padding: 0 12px; }
  .search-header { flex-direction: column; align-items: flex-start; gap: 8px; padding: 12px 0 10px; }
  .searchedForTerm { font-size: 14px; }
  .result-count { font-size: 13px; }
  .right { width: 100%; display: flex; align-items: center; justify-content: space-between; }
  .sort-select { flex: 1; height: 32px; font-size: 14px; margin-left: 8px; }
  .filter-toggle { display: flex; width: 100%; align-items: center; justify-content: space-between; height: 40px; padding: 0 12px; margin-bottom: 10px;
    background: rgba(255,255,255,.08); border: 1px solid rgba(255,255,255,.2); border-radius: 2px; color: #fff; font-size: 14px; font-family: var(--font); cursor: pointer; }
  .filter-toggle svg { transition: transform .15s; }
  .filter-toggle svg.up { transform: rotate(180deg); }
  .search-layout { grid-template-columns: 1fr; gap: 0; }
  .filters { padding: 10px 12px; margin-bottom: 12px; background: rgba(0,0,0,.25); }
  .filters > a { font-size: 14px; padding: 6px 0 6px 8px; }
  .filters .app_tag { font-size: 12px; line-height: 22px; }
  .result-grid { grid-template-columns: 1fr; gap: 8px; }
  /* 单列列表：左侧小胶囊图，右侧名称 / 评测 / 价格 */
  .result-row { display: grid; grid-template-columns: 124px minmax(0, 1fr); grid-template-rows: auto auto auto; column-gap: 10px; padding: 8px; }
  .result-row > a:first-child { grid-column: 1; grid-row: 1 / span 3; align-self: center; }
  .result-row .name { grid-column: 2; grid-row: 1; padding: 0 0 2px; font-size: 14px; }
  .result-row .meta { grid-column: 2; grid-row: 2; padding: 0; }
  .result-row .review { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .result-row .tags { display: none; }
  .bottom { grid-column: 2; grid-row: 3; justify-content: flex-start; gap: 8px; padding: 4px 0 0; }
  .bottom :deep(.discount_block) { height: 24px; }
  .bottom :deep(.discount_pct), .bottom :deep(.discount_final_price) { font-size: 12px; }
  .pageLinks { flex-wrap: wrap; }
  .pagebtn { line-height: 34px; min-width: 34px; text-align: center; }
}
</style>
