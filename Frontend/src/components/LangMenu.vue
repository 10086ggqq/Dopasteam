<template>
  <!-- 语言列表：当前语言带 ✓（Steam 的语言菜单样式） -->
  <a v-for="l in languages" :key="l" class="popup-menu-item lang-item" :class="{ active: l === currentLang }"
     href="javascript:void(0)" @click="$emit('pick', l)">{{ l }}</a>
</template>

<script setup>
defineProps({
  languages: { type: Array, default: () => [] },
  currentLang: { type: String, default: '' },
})
defineEmits(['pick'])
</script>
