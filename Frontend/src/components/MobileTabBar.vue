<template>
  <!-- 手机端底部固定标签栏（参照 Steam 手机版：商店 / 搜索 / 愿望单 / 游戏库 / 菜单） -->
  <nav class="tabbar" aria-label="快捷导航">
    <router-link class="tab" :class="{ active: route.path === '/' }" to="/" aria-label="商店">
      <svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor" aria-hidden="true"><path d="M2.5 3.5h8.1a2 2 0 0 1 1.4.6l9.4 9.4a2 2 0 0 1 0 2.8l-6.1 6.1a2 2 0 0 1-2.8 0l-9.4-9.4a2 2 0 0 1-.6-1.4V3.5Zm4.3 4.3a1.8 1.8 0 1 0 0-3.6 1.8 1.8 0 0 0 0 3.6Z"/></svg>
    </router-link>
    <router-link class="tab" :class="{ active: route.path === '/search' }" to="/search" aria-label="搜索">
      <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 5 5"/></svg>
    </router-link>
    <router-link class="tab" :class="{ active: route.path === '/wishlist' }" to="/wishlist" aria-label="愿望单">
      <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linejoin="round" aria-hidden="true"><path d="m12 3 2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.4l-5.2 2.8 1-5.9-4.3-4.1 5.9-.8Z"/></svg>
    </router-link>
    <router-link class="tab" :class="{ active: route.path === '/library' }" to="/library" aria-label="游戏库">
      <svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor" aria-hidden="true"><path d="M3 3h8v8H3V3Zm10 0h8v8h-8V3ZM3 13h8v8H3v-8Zm10 0h8v8h-8v-8Z"/></svg>
    </router-link>
    <button class="tab" type="button" aria-label="菜单" :aria-expanded="menuOpen" @click="$emit('menu')">
      <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h16"/></svg>
    </button>
  </nav>
</template>

<script setup>
import { useRoute } from 'vue-router'

defineProps({ menuOpen: { type: Boolean, default: false } })
defineEmits(['menu'])

const route = useRoute()
</script>

<style scoped>
.tabbar { display: none; }
@media (max-width: 900px) {
  .tabbar { display: flex; position: fixed; left: 0; right: 0; bottom: 0; height: 48px; background: #171a21; z-index: 1500;
    border-top: 1px solid rgba(255,255,255,.08); padding-bottom: env(safe-area-inset-bottom); }
  .tab { flex: 1; display: flex; align-items: center; justify-content: center; height: 48px; color: #b8b6b4; background: none; border: 0; cursor: pointer; }
  .tab:hover, .tab.active { color: #1a9fff; }
}
</style>
