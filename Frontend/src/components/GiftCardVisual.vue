<template>
  <div class="gc-visual" :class="{ compact }">
    <div class="gc-art" :style="{ background: theme.bg }">
      <div class="gc-glow" :style="{ background: theme.glow }"></div>
      <div class="gc-top">
        <span class="gc-brand">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
            <rect x="3" y="8" width="18" height="13" rx="2" /><path d="M12 8v13M3 12h18M12 8c-2.5 0-4.5-1.2-4.5-3 0-1.4 1.1-2.2 2.3-2.2 1.6 0 2.2 2.2 2.2 5.2Zm0 0c2.5 0 4.5-1.2 4.5-3 0-1.4-1.1-2.2-2.3-2.2-1.6 0-2.2 2.2-2.2 5.2Z" />
          </svg>
          礼物卡
        </span>
        <span class="gc-type">数字礼物卡</span>
      </div>
      <div class="gc-amount" :style="{ color: theme.accent }">¥ {{ Number(amount || 0).toFixed(0) }}</div>
      <div class="gc-bottom">
        <span class="gc-to">{{ recipient ? `致：${recipient}` : 'STEAM 钱包礼品' }}</span>
        <span class="gc-logo">DopaSteam</span>
      </div>
    </div>
    <div v-if="!compact && showMessage" class="gc-message">
      <p class="msg">“{{ message || '祝你游戏愉快！' }}”</p>
      <p v-if="sender" class="from">—— {{ sender }}</p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  amount: { type: [Number, String], default: 30 },
  recipient: { type: String, default: '' },
  message: { type: String, default: '' },
  sender: { type: String, default: '' },
  compact: { type: Boolean, default: false },
  showMessage: { type: Boolean, default: true },
})

const THEMES = {
  30: { bg: 'linear-gradient(135deg, #1e88cf 0%, #0d355c 100%)', accent: '#eaf7ff', glow: 'rgba(103,193,245,.45)' },
  60: { bg: 'linear-gradient(135deg, #2e9c6f 0%, #103b31 100%)', accent: '#e9fff4', glow: 'rgba(120,230,170,.38)' },
  150: { bg: 'linear-gradient(135deg, #6e54dc 0%, #281a52 100%)', accent: '#f2edff', glow: 'rgba(180,150,255,.42)' },
  300: { bg: 'linear-gradient(135deg, #d46730 0%, #4f200d 100%)', accent: '#fff1e5', glow: 'rgba(255,160,90,.4)' },
  600: { bg: 'linear-gradient(135deg, #353f4d 0%, #141922 100%)', accent: '#f6d47c', glow: 'rgba(246,212,124,.35)' },
}

const theme = computed(() => THEMES[Number(props.amount)] || THEMES[30])
</script>

<style scoped>
.gc-visual { width: 100%; }
.gc-art { position: relative; border-radius: 10px; padding: 18px 20px 14px; color: #fff; overflow: hidden; aspect-ratio: 1.586 / 1; box-shadow: 0 10px 24px rgba(0,0,0,.35), inset 0 1px 0 rgba(255,255,255,.2); display: flex; flex-direction: column; justify-content: space-between; }
.gc-glow { position: absolute; right: -40px; top: -50px; width: 200px; height: 200px; border-radius: 50%; filter: blur(8px); pointer-events: none; }
.gc-top, .gc-bottom, .gc-amount { position: relative; z-index: 1; }
.gc-top { display: flex; justify-content: space-between; align-items: center; font-size: 14px; font-weight: 600; letter-spacing: 1px; }
.gc-brand { display: inline-flex; align-items: center; gap: 6px; }
.gc-type { font-size: 11px; font-weight: 400; opacity: .8; letter-spacing: 2px; }
.gc-amount { font-size: 44px; font-weight: 700; line-height: 1; text-shadow: 0 2px 8px rgba(0,0,0,.25); letter-spacing: 1px; }
.gc-bottom { display: flex; justify-content: space-between; align-items: baseline; font-size: 12px; gap: 10px; }
.gc-to { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; opacity: .92; }
.gc-logo { font-size: 12px; font-weight: 700; font-style: italic; opacity: .85; flex: none; }
.gc-message { margin-top: 10px; background: rgba(255,255,255,.05); border-left: 3px solid #67c1f5; padding: 10px 12px; border-radius: 2px; }
.gc-message .msg { margin: 0; color: #e1ebf5; font-size: 13px; line-height: 19px; word-break: break-word; }
.gc-message .from { margin: 6px 0 0; color: #8f98a0; font-size: 12px; text-align: right; }

.compact .gc-art { padding: 10px 12px 8px; border-radius: 6px; box-shadow: 0 4px 10px rgba(0,0,0,.3); }
.compact .gc-top { font-size: 11px; }
.compact .gc-type { display: none; }
.compact .gc-amount { font-size: 28px; }
.compact .gc-bottom { font-size: 10px; }
</style>
