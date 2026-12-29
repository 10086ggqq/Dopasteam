<template>
  <!-- 平台图标：Windows / macOS / Linux（Steam 的 v6 图标样式） -->
  <span class="platforms">
    <svg v-if="list.includes('windows')" class="pico win" viewBox="0 0 16 16" width="16" height="16"><path fill="#dcdedf" d="M1 3.2 7 2.3v5.2H1V3.2ZM1 12.8l6 .9V8.5H1v4.3ZM8 2.1l7-1v6.4H8V2.1ZM8 13.9l7 1V8.5H8v5.4Z"/></svg>
    <svg v-if="list.includes('mac')" class="pico mac" viewBox="0 0 16 16" width="16" height="16"><path fill="#dcdedf" d="M12.6 8.5c0-1.7 1.4-2.5 1.4-2.5-.8-1.1-2-1.3-2.4-1.3-1-.1-2 .6-2.5.6S7.9 4.7 7 4.7c-1.2 0-2.3.7-2.9 1.7-1.2 2.1-.3 5.3.9 7 .6.9 1.3 1.8 2.2 1.8.9 0 1.2-.6 2.3-.6s1.4.6 2.3.6c1 0 1.6-.9 2.2-1.7.7-1 1-2 1-2.1 0 0-2-.8-2-2.9ZM10.9 3.5c.5-.6.8-1.4.7-2.2-.7 0-1.6.5-2.1 1.1-.4.5-.8 1.3-.7 2.2.8.1 1.6-.4 2.1-1.1Z"/></svg>
    <svg v-if="list.includes('linux')" class="pico linux" viewBox="0 0 16 16" width="16" height="16"><path fill="#dcdedf" d="M7.6 1.3c-.3 0-.6.1-.9.2C5.3 2.1 4.8 3.4 4.6 4.7c-.2 1.1-.1 2.3-.6 3.3-.4.8-1.2 1.3-1.7 2-.5.8-.8 1.8-.4 2.7.4.8 1.3 1.3 2.2 1.4.9.2 1.9 0 2.8-.3.4-.1.9-.2 1.3-.2.5 0 1 .2 1.5.3 1 .3 2.1.4 3.1 0 .7-.3 1.2-1 1.2-1.8 0-.9-.5-1.7-1-2.4-.5-.7-1.3-1.2-1.7-2-.5-1-.4-2.2-.6-3.3C9.5 3.4 9 2 7.6 1.3Zm-.1 6.4c.7 0 1.4.4 1.9.9.5.5.8 1.2.7 1.9-.1.7-.7 1.3-1.4 1.4-.7.1-1.5-.2-2-.8-.5-.5-.8-1.3-.6-2 .1-.8.7-1.4 1.4-1.4Z"/></svg>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { platformsOf } from '../utils/format'

const props = defineProps({ game: Object })
const list = computed(() => platformsOf(props.game))
</script>

<style scoped>
.platforms { display: inline-flex; align-items: center; gap: 3px; }
.pico { display: inline-block; opacity: 0.8; }
</style>
