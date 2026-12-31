import axios from 'axios'
import { useUserStore } from '../stores/user'
import router from '../router'

/**
 * axios 实例：统一走 /api（开发时由 Vite 代理到后端 8080）
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

// 请求拦截：带上 Sa-Token 的 token（后端 token-name 配置为 Authorization）
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers['Authorization'] = token
  return config
})

// 响应拦截：统一处理 Result {code,msg,data}，401 自动跳登录页
request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 401) {
        const store = useUserStore()
        store.reset()
        const cur = router.currentRoute.value
        if (cur.path !== '/login') {
          router.push({ path: '/login', query: { redirect: cur.fullPath } })
        }
      }
      return res
    }
    return { code: 200, msg: '操作成功', data: res }
  },
  (error) => {
    const msg = error.response ? `服务器错误（${error.response.status}）` : '网络异常，请稍后再试'
    return Promise.reject({ code: error.response?.status || 500, msg, data: null })
  },
)

export default request

// ---- 业务接口 ----
export const api = {
  // 用户
  me: () => request.get('/user/me'),
  login: (data) => request.post('/user/doLogin', data),
  register: (data) => request.post('/user/register', data),
  logout: () => request.post('/user/logout'),
  // 游戏
  home: () => request.get('/game/home'),
  gamePage: (params) => request.get('/game/page', { params }),
  gameDetail: (id) => request.get(`/game/${id}`),
  filters: () => request.get('/game/filters'),
  // 购物车
  cartList: () => request.get('/cart'),
  cartAdd: (gameId) => request.post(`/cart/${gameId}`),
  cartRemove: (gameId) => request.delete(`/cart/${gameId}`),
  cartClear: () => request.delete('/cart'),
  // 愿望单
  wishlistList: (params) => request.get('/wishlist', { params }),
  wishlistCount: () => request.get('/wishlist/count'),
  wishlistAdd: (gameId) => request.post(`/wishlist/${gameId}`),
  wishlistRemove: (gameId) => request.delete(`/wishlist/${gameId}`),
  wishlistReorder: (gameIds) => request.put('/wishlist/rank', { gameIds }),
  // 礼物卡（购买并赠送、接收进钱包余额）
  giftCardOptions: () => request.get('/giftcard/options'),
  giftCardRecipients: (keyword) => request.get('/giftcard/recipients', { params: { keyword } }),
  giftCardCreate: (data) => request.post('/giftcard', data),
  giftCardPay: (id, payMethod) => request.post(`/giftcard/${id}/pay`, { payMethod }),
  giftCardList: (type) => request.get('/giftcard/mine', { params: { type } }),
  giftCardAccept: (id) => request.post(`/giftcard/${id}/accept`),
  giftCardReject: (id) => request.post(`/giftcard/${id}/reject`),
  // 订单
  checkout: (gameIds) => request.post('/order/checkout', gameIds && gameIds.length ? { gameIds } : {}),
  pay: (orderId, payMethod) => request.post(`/order/${orderId}/pay`, { payMethod }),
  orderList: () => request.get('/order'),
  orderDetail: (id) => request.get(`/order/${id}`),
  library: () => request.get('/order/library'),
}
