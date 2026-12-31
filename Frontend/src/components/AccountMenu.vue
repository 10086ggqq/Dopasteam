<template>
  <!-- 账户下拉菜单：查看个人资料 / 帐户明细 / 商店偏好 / 更改语言（二级列表）/ 退出 -->
  <div role="menu">
    <template v-if="!langSub">
      <router-link class="popup-menu-item" to="/library" @click="$emit('close')">查看我的个人资料</router-link>
      <router-link class="popup-menu-item" to="/account/orders" @click="$emit('close')">帐户明细: <span class="account_name">{{ displayName }}</span></router-link>
      <router-link class="popup-menu-item" to="/giftcards" @click="$emit('close')">我的礼物卡与钱包</router-link>
      <a class="popup-menu-item" href="javascript:void(0)" @click="$emit('close')">商店偏好</a>
      <a class="popup-menu-item" href="javascript:void(0)" @click="langSub = true">更改语言</a>
      <a class="popup-menu-item" href="javascript:void(0)" @click="$emit('logout')">退出帐户...</a>
    </template>
    <template v-else>
      <a class="popup-menu-item back" href="javascript:void(0)" @click="langSub = false">‹ 返回</a>
      <LangMenu :languages="languages" :current-lang="currentLang" @pick="$emit('pick-lang', $event)" />
    </template>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import LangMenu from './LangMenu.vue'

// 菜单每次打开都是重新挂载，所以 langSub 天然会在关闭后复位
const langSub = ref(false)

defineProps({
  displayName: { type: String, default: '' },
  languages: { type: Array, default: () => [] },
  currentLang: { type: String, default: '' },
})
defineEmits(['close', 'logout', 'pick-lang'])
</script>
