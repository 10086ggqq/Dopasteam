<template>
  <div class="list-page">
    <div class="page_content">
      <div class="page-header">
        <h1>愿望单</h1>
        <p>{{ items.length }} 款游戏</p>
      </div>

      <div v-if="loading" class="tip">加载中...</div>
      <div v-else-if="!items.length" class="empty">
        <p>您的愿望单是空的。浏览商店并把感兴趣的游戏加入愿望单，以便在特卖时收到通知。</p>
        <router-link class="btn btnv6_lightblue_blue btn_medium" to="/"><span>浏览 Steam 商店</span></router-link>
      </div>

      <div v-else class="rows">
        <div v-for="w in items" :key="w.id" class="row">
          <router-link :to="`/app/${w.game.id}`"><img :src="gameImg(w.game, 'capsule_231x87.jpg')" :alt="w.game.name" /></router-link>
          <div class="info">
            <router-link class="name" :to="`/app/${w.game.id}`">{{ w.game.name }}</router-link>
            <div class="meta">{{ splitCsv(w.game.tags).slice(0, 3).join(', ') }} &nbsp;|&nbsp; 发行于 {{ w.game.releaseDate }}</div>
          </div>
          <div class="price"><PriceBlock :game="w.game" /></div>
          <div class="actions">
            <a v-if="w.game.owned" class="btn btnv6_white_transparent btn_small" href="javascript:void(0)"><span>已拥有</span></a>
            <a v-else-if="w.game.inCart" class="btn btnv6_white_transparent btn_small" href="javascript:void(0)" @click="$router.push('/cart')"><span>在购物车中</span></a>
            <a v-else class="btn btn_green_steamui btn_small" href="javascript:void(0)" @click="addCart(w)"><span>添加至购物车</span></a>
            <a class="remove" href="javascript:void(0)" @click="remove(w)">移除</a>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, splitCsv } from '../utils/format'
import PriceBlock from '../components/PriceBlock.vue'

const router = useRouter()
const store = useUserStore()
const items = ref([])
const loading = ref(true)

async function load() {
  loading.value = true
  const res = await api.wishlistList()
  if (res.code === 200) items.value = res.data || []
  loading.value = false
}

async function addCart(w) {
  const res = await api.cartAdd(w.game.id)
  if (res.code === 200) { w.game.inCart = true; await store.fetchMe(); router.push('/cart') } else alert(res.msg)
}

async function remove(w) {
  const res = await api.wishlistRemove(w.game.id)
  if (res.code === 200) { items.value = items.value.filter((x) => x.id !== w.id); await store.fetchMe() } else alert(res.msg)
}

onMounted(load)
</script>

<style scoped>
.list-page { min-height: 500px; padding-bottom: 40px; }
.page_content { width: 940px; max-width: 100%; margin: 0 auto; padding: 0 16px; }
.page-header { background: linear-gradient(90deg, #2a475e 0%, #1b2838 100%); padding: 16px 16px 14px; margin: 16px 0 0; display: flex; align-items: baseline; gap: 12px; }
.page-header h1 { font-size: 26px; line-height: 30px; color: #fff; font-weight: 400; }
.page-header p { font-size: 12px; color: #a7bacc; }
.tip { padding: 40px; text-align: center; color: var(--text-dim); }
.empty { text-align: center; padding: 70px 40px; }
.empty p { font-size: 15px; color: #c6d4df; line-height: 22px; margin-bottom: 20px; }
.rows { padding: 8px 0; }
.row { display: grid; grid-template-columns: 231px 1fr auto auto; gap: 16px; align-items: center; padding: 12px 8px; border-bottom: 1px solid rgba(0,0,0,.3); }
.row:hover { background: rgba(255,255,255,.05); }
.row img { width: 231px; height: 87px; object-fit: cover; display: block; background: #000; }
.name { font-size: 15px; color: #67c1f5; display: block; margin-bottom: 4px; }
.name:hover { color: #fff; }
.meta { font-size: 12px; color: #8f98a0; line-height: 17px; }
.price :deep(.discount_block) { height: 26px; }
.actions { display: flex; flex-direction: column; align-items: flex-end; gap: 6px; }
.remove { font-size: 12px; }

/* 手机端：缩略图 + 信息一行，价格与操作另一行 */
@media (max-width: 900px) {
  .page_content { padding: 0 12px; }
  .page-header { margin-top: 12px; padding: 12px; }
  .row { grid-template-columns: 150px minmax(0, 1fr); gap: 8px 12px; padding: 12px 4px; }
  .row img { width: 150px; height: 56px; }
  .name { font-size: 15px; white-space: normal; }
  .price { grid-column: 1; margin-top: 2px; }
  .actions { grid-column: 2; flex-direction: row; align-items: center; justify-content: flex-end; gap: 12px; flex-wrap: wrap; }
  .actions .btn > span { padding: 0 10px; }
  .remove { font-size: 13px; }
}
</style>
