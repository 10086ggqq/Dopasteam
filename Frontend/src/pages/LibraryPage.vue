<template>
  <div class="list-page">
    <div class="page_content wide">
      <div class="page-header">
        <h1>我的游戏库</h1>
        <p>{{ items.length }} 款游戏</p>
        <router-link class="btn btn_green_steamui btn_small link" to="/"><span>去商店逛逛</span></router-link>
      </div>

      <div v-if="loading" class="tip">加载中...</div>
      <div v-else-if="!items.length" class="empty">
        <p>您的游戏库还是空的。购买游戏后，它们会出现在这里。</p>
        <router-link class="btn btnv6_lightblue_blue btn_medium" to="/"><span>浏览 Steam 商店</span></router-link>
      </div>

      <div v-else class="grid">
        <div v-for="it in items" :key="it.id" class="card">
          <router-link :to="`/app/${it.gameId}`"><img :src="gameImg({ id: it.gameId }, 'library_600x900.jpg')" :alt="it.gameName" loading="lazy" /></router-link>
          <div class="body">
            <router-link class="name" :to="`/app/${it.gameId}`">{{ it.gameName }}</router-link>
            <div class="meta">购买于 {{ it.createTime }}</div>
            <div class="meta">{{ it.price > 0 ? '成交价 ' + formatPrice(it.price) : '免费领取' }}</div>
            <div class="foot">
              <span class="owned">已拥有</span>
              <router-link class="play" :to="`/app/${it.gameId}`">查看商店页面</router-link>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { gameImg, formatPrice } from '../utils/format'

const items = ref([])
const loading = ref(true)

onMounted(async () => {
  const res = await api.library()
  if (res.code === 200) items.value = res.data || []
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
.empty p { font-size: 15px; color: #c6d4df; line-height: 22px; margin-bottom: 20px; }
.grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 18px 14px; padding: 20px 0; }
.card { background: rgba(0,0,0,.3); display: flex; flex-direction: column; }
.card img { width: 100%; aspect-ratio: 2 / 3; object-fit: cover; display: block; background: #000; transition: filter .15s; }
.card:hover img { filter: brightness(1.12); }
.body { padding: 10px; display: flex; flex-direction: column; gap: 4px; flex: 1; }
.name { font-size: 14px; color: #67c1f5; line-height: 18px; min-height: 36px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.name:hover { color: #fff; }
.meta { font-size: 11px; color: #8f98a0; line-height: 16px; }
.foot { margin-top: auto; padding-top: 8px; display: flex; justify-content: space-between; align-items: center; }
.owned { font-size: 11px; color: #d2efa9; background: #588a1b; padding: 1px 6px; border-radius: 2px; }
.play { font-size: 12px; }
@media (max-width: 1250px) { .grid { grid-template-columns: repeat(4, 1fr); } }
@media (max-width: 900px) {
  .page_content.wide { padding: 0 12px; }
  .page-header { margin-top: 12px; padding: 12px; flex-wrap: wrap; }
  .page-header .link { margin-left: 0; }
  .grid { grid-template-columns: repeat(2, 1fr); gap: 12px 10px; padding: 14px 0; }
  .name { font-size: 14px; }
}
</style>
