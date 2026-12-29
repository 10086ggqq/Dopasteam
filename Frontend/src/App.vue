<template>
  <div class="site">
    <!-- 结算 / 感谢购买页使用自己的页头页尾，不显示商店头部与页脚 -->
    <GlobalHeader v-if="!isCheckout" v-model:mobile-menu-open="menuOpen" />
    <main class="site-main" :class="{ checkout: isCheckout }">
      <router-view />
    </main>
    <StoreFooter v-if="!isCheckout" />
    <MobileTabBar v-if="!isCheckout" :menu-open="menuOpen" @menu="menuOpen = !menuOpen" />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import GlobalHeader from './components/GlobalHeader.vue'
import StoreFooter from './components/StoreFooter.vue'
import MobileTabBar from './components/MobileTabBar.vue'

const route = useRoute()
const menuOpen = ref(false)
const isCheckout = computed(() => !!route.meta.checkout)

// 切换页面时收起手机端菜单
watch(() => route.fullPath, () => { menuOpen.value = false })
</script>

<style>
.site { display: flex; flex-direction: column; min-height: 100vh; }
.site-main { flex: 1; }
/* 手机端底部固定标签栏高度 */
@media (max-width: 900px) {
  .site-main:not(.checkout) { padding-bottom: 48px; }
}
</style>
