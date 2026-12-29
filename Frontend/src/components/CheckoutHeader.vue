<template>
  <!-- 结算页专用页头：左侧步骤条（支付信息 ▸ 复核 + 购买），右侧品牌 logo -->
  <header class="co-header">
    <div class="co-header-inner">
      <ol class="co-steps">
        <li v-for="(s, i) in steps" :key="s" class="co-step" :class="{ active: i === step, complete: step === 'done' }"
            :aria-current="i === step ? 'step' : null">
          <span>{{ s }}</span>
        </li>
      </ol>
      <router-link to="/" class="co-logo" aria-label="返回 DopaSteam 商店">
        <BrandLogo :size="18" />
      </router-link>
    </div>
  </header>
</template>

<script setup>
import BrandLogo from './BrandLogo.vue'

// step：0 = 支付信息，1 = 复核 + 购买，'done' = 已完成（感谢购买页）
defineProps({ step: { type: [Number, String], default: 0 } })
const steps = ['支付信息', '复核 + 购买']
</script>

<style scoped>
.co-header { background: linear-gradient(90deg, #1a2531 0%, #2a4a63 100%); }
.co-header-inner { width: var(--page-width); max-width: 100%; margin: 0 auto; padding: 0 16px; height: 100px; display: flex; align-items: center;
  justify-content: space-between; }
.co-steps { display: flex; align-items: flex-end; gap: 24px; margin: 0; padding: 0; list-style: none; }
.co-step { position: relative; padding: 8px 14px; font-size: 13px; line-height: 14px; color: #7c8b98; white-space: nowrap; }
/* 未激活步骤之间的 ▸ */
.co-step + li::before { content: ''; position: absolute; left: -14px; top: 50%; margin-top: -4px; border: 4px solid transparent; border-left: 5px solid #7c8b98; }
/* 步骤下方的小三角 */
.co-step::after { content: ''; position: absolute; left: 50%; top: 100%; margin-left: -6px; border: 6px solid transparent; border-top-color: #2a3f55; }
.co-step.active { background: #9ad4f8; color: #fff; font-weight: 500; }
.co-step.active::after { border-top-color: #9ad4f8; }
/* 已完成的步骤（感谢购买页）：绿色 */
.co-step.complete { background: #588a1b; color: #fff; font-weight: 500; }
.co-step.complete::after { border-top-color: #588a1b; }
.co-logo { display: flex; align-items: center; }
@media (max-width: 900px) {
  .co-header-inner { height: 64px; padding: 0 12px; }
  .co-steps { gap: 18px; }
  .co-step { padding: 6px 10px; font-size: 12px; }
  .co-step + li::before { left: -11px; }
  .co-logo :deep(.brand-logo) { --brand-size: 14px; }
}
</style>
