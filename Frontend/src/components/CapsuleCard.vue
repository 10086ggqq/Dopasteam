<template>
  <!-- Steam 首页的大胶囊卡片：图片 + 右下角折扣块 -->
  <router-link class="capsule-card" :to="`/app/${game.id}`" :title="game.name">
    <div class="img-wrap"><img :src="gameImg(game, imgType)" :alt="game.name" loading="lazy" /></div>
    <div class="price-row"><PriceBlock :game="game" /></div>
  </router-link>
</template>

<script setup>
import PriceBlock from './PriceBlock.vue'
import { gameImg } from '../utils/format'

defineProps({
  game: { type: Object, required: true },
  imgType: { type: String, default: 'header_292x136.jpg' },
})
</script>

<style scoped>
.capsule-card { display: block; }
.img-wrap { background: #000; overflow: hidden; }
.img-wrap img { width: 100%; aspect-ratio: 292 / 136; object-fit: cover; display: block; transition: filter .15s, transform .2s; }
.capsule-card:hover img { filter: brightness(1.12); }
.price-row { display: flex; justify-content: flex-end; margin-top: 3px; }
</style>
