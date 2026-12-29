<template>
  <!-- 横向货架：标题 + 副标题 + 查看全部；桌面端三张大卡片 + 左右箭头 + 圆点，手机端横向滑动 + 进度条 -->
  <section class="shelf">
    <div class="title-grid">
      <div>
        <h2 class="home_section_title">{{ title }}</h2>
        <div v-if="subtitle" class="home_section_subtitle">{{ subtitle }}</div>
        <div v-if="isMobile" ref="progressRef" class="m-progress" role="presentation" title="按住或点击滑动浏览" @pointerdown="onProgressDown"><div class="thumb" :style="thumbStyle"></div></div>
      </div>
      <router-link v-if="seeAllTo" class="btn btnv6_white_transparent btn_small btn_medium see-all" :to="seeAllTo"><span>查看全部</span></router-link>
    </div>

    <div class="shelf-body">
      <button v-if="!isMobile" class="arrow left" type="button" aria-label="上一页" @click="prev">
        <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="3"><path d="M15 5 8 12l7 7"/></svg>
      </button>
      <div ref="cardsRef" v-h-scroll class="cards h-scroll" :class="{ 'm-scroll': isMobile }" @scroll.passive="onScroll">
        <router-link v-for="g in visibleItems" :key="g.id" class="big-card" :to="`/app/${g.id}`">
          <div class="img-wrap"><img :src="gameImg(g, 'header.jpg')" :alt="g.name" loading="lazy" /></div>
          <div class="price-row"><PriceBlock :game="g" /></div>
        </router-link>
      </div>
      <button v-if="!isMobile" class="arrow right" type="button" aria-label="下一页" @click="next">
        <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="3"><path d="m9 5 7 7-7 7"/></svg>
      </button>
    </div>

    <div v-if="!isMobile" class="dots">
      <span v-for="(_, i) in pageCount" :key="i" class="dot" :class="{ active: i === page }" @click="page = i"></span>
    </div>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import PriceBlock from './PriceBlock.vue'
import { gameImg } from '../utils/format'
import { useIsMobile } from '../composables/useMobile'

const props = defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  items: { type: Array, default: () => [] },
  perPage: { type: Number, default: 3 },
  seeAllTo: { type: [String, Object], default: null },
})

const isMobile = useIsMobile()
const page = ref(0)
const pageCount = computed(() => Math.max(1, Math.ceil(props.items.length / props.perPage)))
const pageItems = computed(() => props.items.slice(page.value * props.perPage, page.value * props.perPage + props.perPage))
// 手机端不做分页，全部放进横向滚动区
const visibleItems = computed(() => (isMobile.value ? props.items : pageItems.value))

function prev() { page.value = (page.value - 1 + pageCount.value) % pageCount.value }
function next() { page.value = (page.value + 1) % pageCount.value }

// 手机端标题下的滚动进度条：滑块长度 = 可视占比，位置随滚动移动
const cardsRef = ref(null)
const progressRef = ref(null)
const ratio = ref(1)
const leftPct = ref(0)
const thumbStyle = computed(() => {
  const w = Math.max(12, ratio.value * 100)
  const l = Math.min(100 - w, Math.max(0, leftPct.value))
  return { width: w + '%', left: l + '%' }
})
function measure() {
  const el = cardsRef.value
  if (!el) return
  const maxScroll = el.scrollWidth - el.clientWidth
  ratio.value = el.scrollWidth > 0 ? Math.min(1, el.clientWidth / el.scrollWidth) : 1
  leftPct.value = maxScroll > 0 ? (el.scrollLeft / maxScroll) * (100 - ratio.value * 100) : 0
}
function onScroll() { measure() }
// 进度条支持点击和按住拖动
function onProgressDown(e) {
  const track = progressRef.value
  const el = cardsRef.value
  if (!track || !el) return
  e.preventDefault()
  const move = (clientX) => {
    const r = track.getBoundingClientRect()
    const ratioPos = Math.min(1, Math.max(0, (clientX - r.left) / r.width))
    el.scrollLeft = ratioPos * (el.scrollWidth - el.clientWidth)
    measure()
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
let ro = null
onMounted(() => {
  measure()
  if (typeof ResizeObserver !== 'undefined' && cardsRef.value) { ro = new ResizeObserver(measure); ro.observe(cardsRef.value) }
})
watch(() => props.items, measure)
onBeforeUnmount(() => { if (ro) ro.disconnect() })
</script>

<style scoped>
.shelf { background: rgba(31, 46, 63, 0.8); border-radius: 4px; padding: 16px 16px 10px; margin-bottom: 30px; }
.title-grid { display: grid; grid-template-columns: 1fr auto; align-items: center; padding: 8px 16px 10px; }
.home_section_title { font-size: 21px; font-weight: 600; color: #fff; line-height: 22px; text-shadow: 1px 1px 8px rgba(10, 50, 81, .85); }
.home_section_subtitle { font-size: 18px; color: rgba(255,255,255,.7); line-height: 27px; text-shadow: 1px 1px 2px rgba(0,0,0,.25); }
.see-all { margin-right: -8px; }
.see-all > span { font-size: 13px; font-weight: 500; line-height: 20px; }
.m-progress { display: none; }

.shelf-body { display: grid; grid-template-columns: 60px 1fr 60px; align-items: center; }
.cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.big-card { display: block; }
.img-wrap { background: #000; overflow: hidden; }
.img-wrap img { width: 100%; aspect-ratio: 381 / 219; object-fit: cover; display: block; transition: filter .15s; }
.big-card:hover img { filter: brightness(1.12); }
.price-row { display: flex; justify-content: flex-end; margin-top: 0; }
.price-row :deep(.discount_block) { height: 28px; }

.arrow { width: 100%; height: 160px; background: rgba(0,0,0,.45); border: 0; color: #fff; display: flex; align-items: center; justify-content: center;
  cursor: pointer; opacity: .85; }
.arrow:hover { opacity: 1; background: rgba(0,0,0,.6); }
.arrow.left { border-radius: 2px 0 0 2px; }
.arrow.right { border-radius: 0 2px 2px 0; }

.dots { display: flex; justify-content: center; gap: 7px; padding: 12px 0 4px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: rgba(255,255,255,.35); cursor: pointer; }
.dot.active { background: #fff; }

/* 手机端：横向滑动 + 标题下方的蓝色进度条 */
@media (max-width: 900px) {
  .shelf { padding: 12px 12px 10px; margin-bottom: 14px; border-radius: 0; }
  .title-grid { padding: 4px 0 8px; }
  .home_section_title { font-size: 18px; line-height: 22px; }
  .home_section_subtitle { font-size: 14px; line-height: 20px; }
  .see-all > span { font-size: 12px; }
  .m-progress { display: block; position: relative; height: 4px; background: rgba(255,255,255,.16); border-radius: 4px; margin-top: 10px; cursor: pointer; touch-action: none; }
  .m-progress .thumb { position: absolute; top: 0; height: 100%; background: #1a9fff; border-radius: 4px; }
  .shelf-body { display: block; }
  .arrow, .dots { display: none; }
  .cards.m-scroll { display: flex; overflow-y: hidden; gap: 10px; }
  .big-card { flex: 0 0 72%; }
  .price-row :deep(.discount_block) { height: 30px; }
}
</style>
