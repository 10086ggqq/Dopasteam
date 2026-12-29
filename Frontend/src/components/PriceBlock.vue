<template>
  <!-- Steam 的折扣价格块：[-30%] [¥ 268.00  ¥ 187.60] -->
  <div v-if="game" class="discount_block" :class="{ no_discount: !game.discount, game_purchase_discount: large }">
    <template v-if="game.isFree">
      <div class="discount_prices"><div class="discount_final_price free">免费</div></div>
    </template>
    <template v-else-if="game.discount">
      <div class="discount_pct">-{{ game.discount }}%</div>
      <div class="discount_prices">
        <div class="discount_original_price">{{ formatPrice(game.originalPrice) }}</div>
        <div class="discount_final_price">{{ formatPrice(game.price) }}</div>
      </div>
    </template>
    <template v-else>
      <div class="discount_prices"><div class="discount_final_price">{{ formatPrice(game.price) }}</div></div>
    </template>
  </div>
</template>

<script setup>
import { formatPrice } from '../utils/format'

defineProps({
  game: { type: Object, required: true },
  large: { type: Boolean, default: false },
})
</script>
