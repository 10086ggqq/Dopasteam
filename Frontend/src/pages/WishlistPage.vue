<template>
  <div class="wishlist-page">
    <div class="page_content">
      <div class="page-header">
        <h1>愿望单</h1>
        <p>({{ total }})</p>
      </div>

      <div v-if="loading" class="tip">加载中...</div>

      <template v-else>
        <!-- 工具栏：搜索 + 排序（与真实 Steam 愿望单一致） -->
        <div v-if="total > 0" class="toolbar">
          <input v-model="keyword" class="search" type="search" placeholder="搜索您的愿望单" @input="onSearch" />
          <div class="sort">
            <label>排序方式：</label>
            <select v-model="sort" @change="load">
              <option value="rank">您的排名</option>
              <option value="name">名称</option>
              <option value="price_asc">价格从低到高</option>
              <option value="price_desc">价格从高到低</option>
              <option value="discount">折扣</option>
              <option value="release">发行日期</option>
              <option value="added">添加日期</option>
            </select>
          </div>
        </div>
        <p v-if="canDrag" class="drag-hint">拖拽左侧手柄可调整您的排名，排名越靠前越优先。</p>

        <div v-if="!items.length" class="empty">
          <p>{{ total === 0 ? '您的愿望单是空的。浏览商店并把感兴趣的游戏加入愿望单，以便在特卖时收到通知。' : '没有符合搜索条件的愿望单项目。' }}</p>
          <router-link v-if="total === 0" class="btn btnv6_lightblue_blue btn_medium" to="/"><span>浏览 Steam 商店</span></router-link>
        </div>

        <div v-else class="rows">
          <div
            v-for="(w, i) in items" :key="w.id"
            class="row" :class="{ draggable: canDrag, dragging: dragIndex === i, 'drag-over': overIndex === i }"
            :draggable="canDrag"
            @dragstart="onDragStart(i, $event)" @dragover.prevent="onDragOver(i)" @drop.prevent="onDrop(i)" @dragend="onDragEnd"
          >
            <span v-if="canDrag" class="grip" title="拖拽调整排名">⋮⋮</span>
            <router-link class="cap" :to="`/app/${w.game.id}`"><img :src="gameImg(w.game, 'capsule_231x87.jpg')" :alt="w.game.name" /></router-link>
            <div class="info">
              <router-link class="name" :to="`/app/${w.game.id}`">{{ w.game.name }}</router-link>
              <div class="meta">{{ splitCsv(w.game.tags).slice(0, 3).join(', ') }}</div>
              <div class="meta date">{{ w.game.comingSoon ? '即将推出' : '发行于 ' + w.game.releaseDate }}</div>
            </div>
            <div class="price"><PriceBlock :game="w.game" /></div>
            <div class="actions">
              <a v-if="w.game.owned" class="btn btnv6_white_transparent btn_small" href="javascript:void(0)"><span>在库中</span></a>
              <a v-else-if="w.game.comingSoon" class="btn btnv6_white_transparent btn_small disabled" href="javascript:void(0)"><span>即将推出</span></a>
              <a v-else-if="w.game.inCart" class="btn btnv6_white_transparent btn_small" href="javascript:void(0)" @click="$router.push('/cart')"><span>在购物车中</span></a>
              <a v-else class="btn btn_green_steamui btn_small" href="javascript:void(0)" @click="addCart(w)"><span>添加至购物车</span></a>
              <a class="remove" href="javascript:void(0)" title="从愿望单移除" @click="remove(w)">✕</a>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { gameImg, splitCsv } from '../utils/format'
import PriceBlock from '../components/PriceBlock.vue'

const router = useRouter()
const store = useUserStore()
const items = ref([])
const total = ref(0)
const loading = ref(true)
const keyword = ref('')
const sort = ref('rank')

// 仅在“您的排名”且无搜索词时允许拖拽重排
const canDrag = computed(() => sort.value === 'rank' && !keyword.value.trim())

const dragIndex = ref(null)
const overIndex = ref(null)

async function load() {
  loading.value = true
  try {
    const [res, c] = await Promise.all([
      api.wishlistList({ keyword: keyword.value.trim(), sort: sort.value }),
      api.wishlistCount(), // 轻量计数接口，总数不受搜索影响
    ])
    if (res && res.code === 200) items.value = res.data || []
    if (c && c.code === 200) total.value = c.data || 0
  } catch (e) {
    /* 网络异常时保留原列表 */
  } finally {
    loading.value = false
  }
}

let searchTimer = null
function onSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 250)
}

function onDragStart(i, e) {
  dragIndex.value = i
  e.dataTransfer.effectAllowed = 'move'
  try { e.dataTransfer.setData('text/plain', String(i)) } catch (err) { /* 忽略 */ }
}
function onDragOver(i) { overIndex.value = i }
function onDragEnd() { dragIndex.value = null; overIndex.value = null }
async function onDrop(i) {
  const from = dragIndex.value
  onDragEnd()
  if (from === null || from === i) return
  const arr = [...items.value]
  const [moved] = arr.splice(from, 1)
  arr.splice(i, 0, moved)
  const prev = items.value
  items.value = arr
  try {
    const res = await api.wishlistReorder(arr.map((w) => w.game.id))
    if (res.code !== 200) { items.value = prev; load() }
  } catch (e) { items.value = prev; load() }
}

async function addCart(w) {
  try {
    const res = await api.cartAdd(w.game.id)
    if (res.code === 200) { w.game.inCart = true; await store.fetchMe(); router.push('/cart') } else alert(res.msg)
  } catch (e) { alert(e.msg || '操作失败，请稍后再试') }
}

async function remove(w) {
  try {
    const res = await api.wishlistRemove(w.game.id)
    if (res.code === 200) {
      items.value = items.value.filter((x) => x.id !== w.id)
      total.value = Math.max(0, total.value - 1)
      await store.fetchMe()
    } else alert(res.msg)
  } catch (e) { alert(e.msg || '网络异常，请稍后再试') }
}

onMounted(load)
</script>

<style scoped>
.wishlist-page { min-height: 500px; padding-bottom: 40px; }
.page_content { width: 940px; max-width: 100%; margin: 0 auto; padding: 0 16px; }
.page-header { background: linear-gradient(90deg, #2a475e 0%, #1b2838 100%); padding: 16px 16px 14px; margin: 16px 0 0; display: flex; align-items: baseline; gap: 10px; }
.page-header h1 { font-size: 26px; line-height: 30px; color: #fff; font-weight: 400; }
.page-header p { font-size: 14px; color: #a7bacc; }
.tip { padding: 40px; text-align: center; color: var(--text-dim); }

.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 16px; padding: 14px 0 4px; }
.search { width: 320px; max-width: 50%; height: 32px; background: rgba(0,0,0,.3); border: 1px solid #000; box-shadow: 1px 1px 0 0 rgba(91,132,181,.2); border-radius: 2px; color: #fff; font-size: 13px; padding: 0 10px; outline: none; font-family: var(--font); }
.search::placeholder { color: #8f98a0; }
.sort { display: flex; align-items: center; gap: 6px; font-size: 12px; color: #8f98a0; }
.sort select { background: #3d4450; color: #fff; border: 1px solid #000; border-radius: 2px; font-size: 12px; height: 28px; padding: 0 6px; outline: none; font-family: var(--font); }
.drag-hint { font-size: 12px; color: #8f98a0; padding: 4px 0 0; }

.empty { text-align: center; padding: 70px 40px; }
.empty p { font-size: 15px; color: #c6d4df; line-height: 22px; margin-bottom: 20px; }

.rows { padding: 8px 0; }
.row { display: grid; grid-template-columns: auto 231px 1fr auto auto; gap: 14px; align-items: center; padding: 12px 8px; border-bottom: 1px solid rgba(0,0,0,.3); }
.row:hover { background: rgba(255,255,255,.05); }
.row.draggable { cursor: grab; }
.row.dragging { opacity: .4; }
.row.drag-over { border-top: 2px solid #67c1f5; }
.grip { color: #8f98a0; font-size: 14px; letter-spacing: -2px; user-select: none; cursor: grab; }
.cap img { width: 231px; height: 87px; object-fit: cover; display: block; background: #000; }
.name { font-size: 15px; color: #67c1f5; display: block; margin-bottom: 4px; }
.name:hover { color: #fff; }
.meta { font-size: 12px; color: #8f98a0; line-height: 17px; }
.meta.date { color: #798a95; }
.price :deep(.discount_block) { height: 26px; }
.actions { display: flex; align-items: center; gap: 10px; }
.actions .disabled { opacity: .5; pointer-events: none; }
.remove { color: #8f98a0; font-size: 14px; }
.remove:hover { color: #fff; }

@media (max-width: 900px) {
  .page_content { padding: 0 12px; }
  .page-header { margin-top: 12px; padding: 12px; }
  .toolbar { flex-direction: column; align-items: stretch; }
  .search { width: 100%; max-width: 100%; }
  .sort { justify-content: flex-end; }
  .row { grid-template-columns: 150px minmax(0, 1fr); gap: 8px 12px; padding: 12px 4px; }
  .grip { display: none; }
  .cap img { width: 150px; height: 56px; }
  .name { font-size: 15px; white-space: normal; }
  .price { grid-column: 1; margin-top: 2px; }
  .actions { grid-column: 2; justify-content: flex-end; flex-wrap: wrap; }
}
</style>
