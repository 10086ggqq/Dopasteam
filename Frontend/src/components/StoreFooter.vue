<template>
  <footer id="footer">
    <div class="content">
      <div class="main">
        <div class="logos">
          <a href="javascript:void(0)" aria-label="Valve" class="valve">
            <svg viewBox="0 0 95 27" width="80" height="23" fill="currentColor"><path d="M29.1289 15.142H32.6305L30.8018 8.41162L29.1289 15.142Z"/><path d="M0 27H91.2646V0H0V27ZM14.822 21.4914H11.9334L7.21098 5.58171H10.3333L13.3777 17.591L16.3442 5.58171H19.6172L14.822 21.4914ZM34.3041 21.4914L33.2391 17.5127H28.5218C28.5218 17.5127 27.701 20.7134 27.5347 21.4131C26.584 21.4862 24.2617 21.4131 24.2617 21.4131L28.7504 5.58171H33.0105L37.4992 21.4914H34.3041ZM54.3889 21.4914H44.6478V5.58171H47.7702V18.8128H54.3889V21.4914ZM65.8028 21.4914H62.987L58.1918 5.58171H61.392L64.4365 17.4396L67.4029 5.58171H70.598L65.8028 21.4914ZM83.7627 7.64939H79.5026V9.9416H83.3835V12.0041H79.5026V14.3746H83.7627V16.4423H77.144V5.58171H83.7627V7.64939Z"/></svg>
          </a>
          <router-link to="/" class="steam" aria-label="DopaSteam">
            <BrandLogo :size="13" />
          </router-link>
        </div>
        <p>© 2026 Valve Corporation。保留所有权利。所有商标均为其在美国及其他国家/地区的各自持有者所有。</p>
        <p>所有的价格均已包含增值税（如适用）。</p>
      </div>
      <div class="col">
        <h5>Steam</h5>
        <a href="javascript:void(0)">关于 Steam</a>
        <a href="javascript:void(0)">Steam 订户协议</a>
        <a href="javascript:void(0)">Steamworks</a>
        <a href="javascript:void(0)">Steam 分销</a>
        <a href="javascript:void(0)">礼物卡</a>
      </div>
      <div class="col">
        <h5>Valve</h5>
        <a href="javascript:void(0)">关于 Valve</a>
        <a href="javascript:void(0)">工作机会</a>
        <a href="javascript:void(0)">硬件</a>
        <a href="javascript:void(0)">回收</a>
        <a href="javascript:void(0)">法律信息</a>
      </div>
      <div class="col">
        <h5>&nbsp;</h5>
        <a href="javascript:void(0)">隐私</a>
        <a href="javascript:void(0)">无障碍</a>
        <a href="javascript:void(0)">通知与政策</a>
        <a href="javascript:void(0)">Cookie</a>
        <a href="javascript:void(0)">退款</a>
      </div>
      <div class="col">
        <h5>更多</h5>
        <a href="javascript:void(0)">下载 Steam</a>
        <a href="javascript:void(0)">下载手机应用</a>
        <router-link to="/">联系客服</router-link>
        <router-link to="/account/orders">我的帐户</router-link>
      </div>
    </div>
  </footer>
</template>

<script setup>
import BrandLogo from './BrandLogo.vue'
</script>

<style scoped>
#footer { background: rgba(15, 25, 36, 0.9); padding: 40px 16px; margin-top: 40px; color: #8b929a; font-size: 12px; }
.content { width: var(--page-width); max-width: 100%; margin: 0 auto; display: grid; grid-template-columns: fit-content(400px) repeat(4, max-content);
  gap: 36px; justify-content: center; align-items: start; }
.main { display: flex; flex-direction: column; gap: 16px; max-width: 400px; line-height: 17px; }
.logos { display: flex; align-items: center; gap: 24px; color: #8b929a; }
.logos a { color: #8b929a; display: inline-flex; }
.logos a:hover { color: #c6d4df; }
.logos :deep(.brand-logo) { color: #8b929a; }
.logos a:hover :deep(.brand-logo) { color: #c6d4df; }
.main p { line-height: 17px; }
.col { display: flex; flex-direction: column; gap: 6px; }
.col h5 { font-size: 10px; font-weight: 700; text-transform: uppercase; color: #67707b; letter-spacing: 0.5px; margin: 0 0 4px; }
.col a { color: #8b929a; line-height: 17px; }
.col a:hover { color: #fff; }
@media (max-width: 1000px) { .content { grid-template-columns: 1fr 1fr; } }
@media (max-width: 900px) {
  #footer { padding: 24px 12px; margin-top: 24px; }
  .content { grid-template-columns: 1fr 1fr; gap: 20px 16px; }
  .main { grid-column: 1 / -1; max-width: none; }
  .col a { padding: 3px 0; }
}
</style>
