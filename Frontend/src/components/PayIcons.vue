<template>
  <!-- 结算页右侧“我们接受以下安全支付方式”的四个图标（按 Steam 样式简化的矢量图） -->
  <div class="pay-icons" aria-label="支持的支付方式：Visa、Mastercard、支付宝、微信支付">
    <svg viewBox="0 0 46 28" role="img" aria-label="Visa"><rect width="46" height="28" rx="3" fill="#fff"/><text x="23" y="19" text-anchor="middle" font-family="Arial, Helvetica, sans-serif" font-size="12" font-weight="800" font-style="italic" fill="#1a1f71" letter-spacing="-.5">VISA</text></svg>
    <svg viewBox="0 0 46 28" role="img" aria-label="Mastercard"><rect width="46" height="28" rx="3" fill="#16213e"/><circle cx="18.5" cy="12" r="7" fill="#eb001b"/><circle cx="27.5" cy="12" r="7" fill="#f79e1b" fill-opacity=".88"/><text x="23" y="25" text-anchor="middle" font-family="Arial, Helvetica, sans-serif" font-size="4.6" fill="#fff">mastercard</text></svg>
    <svg viewBox="0 0 46 28" role="img" aria-label="支付宝"><rect width="46" height="28" rx="3" fill="#fff"/><text x="23" y="18" text-anchor="middle" font-family="Arial, Helvetica, sans-serif" font-size="10" font-weight="700" fill="#1677ff">Alipay</text></svg>
    <svg viewBox="0 0 46 28" role="img" aria-label="微信支付"><rect width="46" height="28" rx="3" fill="#fff"/><path d="M19 7c-4.4 0-8 2.9-8 6.5 0 2 1.1 3.8 2.9 5l-.7 2.3 2.6-1.3c.7.2 1.5.3 2.2.3h.4a5.6 5.6 0 0 1-.3-1.8c0-3.3 3.2-6 7.1-6h.3C25 9 22.3 7 19 7Zm-2.8 4.4a1 1 0 1 1 0 2 1 1 0 0 1 0-2Zm5.6 0a1 1 0 1 1 0 2 1 1 0 0 1 0-2Z" fill="#09bb07"/><path d="M35 18.6c0-2.9-2.9-5.2-6.4-5.2s-6.4 2.3-6.4 5.2 2.9 5.2 6.4 5.2c.7 0 1.4-.1 2-.3l2.1 1-.5-1.9c1.7-1 2.8-2.4 2.8-4Zm-8.5-1a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Zm4.2 0a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Z" fill="#09bb07"/></svg>
  </div>
</template>

<style scoped>
.pay-icons { display: flex; gap: 6px; margin-top: 10px; }
.pay-icons svg { width: 46px; height: 28px; border-radius: 3px; display: block; box-shadow: 0 0 0 1px rgba(255,255,255,.15); }
</style>
