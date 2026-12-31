import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const routes = [
  { path: '/', name: 'home', component: () => import('../pages/HomePage.vue'), meta: { title: '欢迎来到 DopaSteam' } },
  { path: '/app/:id', name: 'app', component: () => import('../pages/GameDetailPage.vue'), meta: { title: 'DopaSteam 上的游戏' } },
  { path: '/search', name: 'search', component: () => import('../pages/SearchPage.vue'), meta: { title: 'DopaSteam 搜索' }, props: true },
  { path: '/cart', name: 'cart', component: () => import('../pages/CartPage.vue'), meta: { title: '您的购物车', auth: true } },
  // 结算与感谢购买页：不带商店头部 / 页脚（meta.checkout）
  { path: '/checkout/:orderId', name: 'checkout', component: () => import('../pages/CheckoutPage.vue'), meta: { title: '购买', auth: true, checkout: true }, props: true },
  { path: '/checkout/success/:orderId', name: 'purchase-success', component: () => import('../pages/PurchaseSuccessPage.vue'), meta: { title: '感谢您的购买', auth: true, checkout: true }, props: true },
  { path: '/login', name: 'login', component: () => import('../pages/LoginPage.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'register', component: () => import('../pages/RegisterPage.vue'), meta: { title: '创建账户' } },
  { path: '/wishlist', name: 'wishlist', component: () => import('../pages/WishlistPage.vue'), meta: { title: '愿望单', auth: true } },
  { path: '/giftcards', name: 'giftcards', component: () => import('../pages/GiftCardPage.vue'), meta: { title: '礼物卡', auth: true } },
  { path: '/library', name: 'library', component: () => import('../pages/LibraryPage.vue'), meta: { title: '我的游戏库', auth: true } },
  { path: '/account/orders', name: 'orders', component: () => import('../pages/OrdersPage.vue'), meta: { title: '购买记录', auth: true } },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, saved) {
    return saved || { top: 0 }
  },
})

// 页面标题 + 登录校验
router.beforeEach(async (to) => {
  document.title = to.meta.title ? `${to.meta.title} — DopaSteam` : 'DopaSteam'
  const store = useUserStore()
  if (!store.loaded) await store.fetchMe()
  if (to.meta.auth && !store.loggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
})

export default router
