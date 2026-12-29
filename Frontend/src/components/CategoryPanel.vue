<template>
  <!-- 按类型精选面板：标题 + 副标题，2×2 胶囊，底部“查看更多” -->
  <section class="discounts-block">
    <div class="home_title_ctn">
      <h2 class="home_section_title">{{ title }} 游戏</h2>
      <div class="home_section_subtitle">精选标签</div>
    </div>
    <div class="grid">
      <router-link v-for="g in items" :key="g.id" class="cap" :to="`/app/${g.id}`">
        <img :src="gameImg(g, 'header.jpg')" :alt="g.name" loading="lazy" />
        <div class="price-row"><PriceBlock :game="g" /></div>
      </router-link>
    </div>
    <div class="see-more">
      <router-link class="btn btnv6_white_transparent btn_small_tall" :to="moreTo"><span>查看更多</span></router-link>
    </div>
  </section>
</template>

<script setup>
import PriceBlock from './PriceBlock.vue'
import { gameImg } from '../utils/format'

defineProps({
  title: { type: String, required: true },
  items: { type: Array, default: () => [] },
  moreTo: { type: [String, Object], default: '/' },
})
</script>

<style scoped>
.discounts-block { background: rgba(42, 71, 94, 0.6); border-radius: 4px; padding: 0 16px 12px; }
.home_title_ctn { padding: 0 0 10px; }
.home_section_title { font-size: 21px; font-weight: 600; color: #fff; line-height: 32px; }
.home_section_subtitle { font-size: 18px; color: rgba(255,255,255,.7); line-height: 27px; text-shadow: 1px 1px 2px rgba(0,0,0,.25); }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.cap { display: block; }
.cap img { width: 100%; aspect-ratio: 292 / 136; object-fit: cover; display: block; background: #000; }
.cap:hover img { filter: brightness(1.12); }
.price-row { display: flex; justify-content: flex-end; margin-top: 3px; }
.see-more { display: flex; justify-content: flex-end; margin-top: 14px; }
@media (max-width: 900px) {
  .discounts-block { border-radius: 0; padding: 0 12px 12px; }
  .home_title_ctn { padding: 10px 0 8px; }
  .home_section_title { font-size: 18px; line-height: 22px; }
  .home_section_subtitle { font-size: 14px; line-height: 20px; }
  .grid { gap: 8px; }
}
</style>
