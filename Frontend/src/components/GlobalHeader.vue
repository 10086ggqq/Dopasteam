<template>
  <header class="global-header">
    <!-- ====================== 桌面端 ====================== -->
    <!-- 第一行：Logo + 主导航 + 账户区 -->
    <div class="gh-top">
      <div class="content">
        <router-link to="/" class="logo" aria-label="DopaSteam 主页链接">
          <BrandLogo :size="27" />
        </router-link>

        <nav class="supernav">
          <router-link to="/" class="menuitem" :class="{ supernav_active: true }">商店</router-link>
          <a class="menuitem" href="javascript:void(0)">社区</a>
          <a class="menuitem" href="javascript:void(0)">关于</a>
          <a class="menuitem" href="javascript:void(0)">客服</a>
        </nav>

        <div class="global-actions">
          <a class="install-btn" href="javascript:void(0)" @click.prevent>
            <svg class="ico" viewBox="0 0 16 16" width="16" height="16" fill="currentColor" aria-hidden="true">
              <path d="M8 1a3 3 0 1 1 0 6 3 3 0 0 1 0-6Zm0 7.2c.4 0 .7.3.7.7v3.1l1.6-1.6a.7.7 0 0 1 1 1l-2.8 2.8a.7.7 0 0 1-1 0L4.7 11.3a.7.7 0 1 1 1-1l1.6 1.6V8.9c0-.4.3-.7.7-.7ZM2 13.2h12a.7.7 0 0 1 0 1.4H2a.7.7 0 0 1 0-1.4Z"/>
            </svg>
            <span>安装 Steam</span>
          </a>

          <template v-if="!store.loggedIn">
            <router-link class="global-action-link" :to="{ path: '/login', query: { redirect: route.fullPath } }">登录</router-link>
            <span class="sep">|</span>
            <div ref="langRef" class="pulldown" :class="{ open: openMenu === 'lang' }">
              <a class="global-action-link pulldown-link" href="javascript:void(0)" :aria-expanded="openMenu === 'lang'" @click="toggleMenu('lang')">语言
                <svg viewBox="0 0 12 12" width="9" height="9" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
              </a>
              <transition name="drop">
                <div v-if="openMenu === 'lang'" class="popup lang-popup">
                  <LangMenu :languages="languages" :current-lang="currentLang" @pick="pickLang" />
                </div>
              </transition>
            </div>
          </template>

          <template v-else>
            <a class="bell" href="javascript:void(0)" aria-label="通知">
              <svg viewBox="0 0 16 16" width="14" height="14" fill="currentColor"><path d="M8 1.5a4.5 4.5 0 0 0-4.5 4.5v3l-1 2v.5h11V11l-1-2V6A4.5 4.5 0 0 0 8 1.5Zm0 13a1.8 1.8 0 0 0 1.7-1.2H6.3A1.8 1.8 0 0 0 8 14.5Z"/></svg>
            </a>
            <!-- 账户下拉：与 Steam 一致，点击用户名展开，菜单覆盖在第二行导航之上 -->
            <div ref="accountRef" class="account pulldown" :class="{ open: openMenu === 'account' }">
              <a class="account-btn" href="javascript:void(0)" :aria-expanded="openMenu === 'account'" aria-haspopup="menu" @click="toggleMenu('account')">
                <span class="username">{{ displayName }}</span>
                <svg class="caret" viewBox="0 0 12 12" width="9" height="9" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
              </a>
              <div class="player-avatar"><img :src="store.user?.avatar || '/avatar-default.svg'" alt="" /></div>
              <transition name="drop">
                <div v-if="openMenu === 'account'" class="popup account-popup">
                  <AccountMenu :display-name="displayName" :languages="languages" :current-lang="currentLang"
                               @close="openMenu = ''" @pick-lang="pickLang" @logout="doLogout" />
                </div>
              </transition>
            </div>
          </template>
        </div>
      </div>
    </div>

    <!-- 第二行：商店分类导航 + 搜索 + 愿望单/购物车（滚动时吸顶） -->
    <div class="store-nav">
      <div class="content">
        <div ref="navRef" class="nav-items">
          <div v-for="m in menus" :key="m.label" class="nav-item" :class="{ open: openMenu === m.label }"
               @mouseenter="onNavEnter(m.label)" @mouseleave="onNavLeave">
            <button type="button" class="nav-btn" :aria-expanded="openMenu === m.label" @click="onNavClick(m.label)">
              <span>{{ m.label }}</span>
              <svg viewBox="0 0 12 12" width="12" height="12" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
            </button>
            <div v-if="openMenu === m.label" class="popup nav-popup">
              <template v-for="(it, i) in m.items" :key="i">
                <router-link v-if="it.to" class="popup-menu-item" :to="it.to" @click="openMenu = ''">{{ it.t }}</router-link>
                <a v-else class="popup-menu-item" href="javascript:void(0)">{{ it.t }}</a>
              </template>
            </div>
          </div>
        </div>

        <div class="nav-right">
          <form class="search-form" role="search" @submit.prevent="doSearch">
            <input v-model="keyword" type="search" placeholder="搜索商店" aria-label="搜索商店" />
            <button type="submit" aria-label="搜索">
              <svg viewBox="0 0 18 18" width="18" height="18" fill="none">
                <path fill="currentColor" d="M13.83 12.08a7.1 7.1 0 1 0-1.75 1.75l3.4 3.4a1.24 1.24 0 0 0 1.75-1.75l-3.4-3.4Zm-5.7 1.06a4.94 4.94 0 1 1 0-9.88 4.94 4.94 0 0 1 0 9.88Z"/>
              </svg>
            </button>
          </form>

          <router-link class="nav-wishlist nav-gift" to="/giftcards" title="购买和发送礼物卡">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.4" aria-hidden="true"><rect x="1.8" y="5.5" width="12.4" height="8.5" rx="1"/><path d="M8 5.5V14M1.8 8h12.4M8 5.5c-1.8 0-3-.8-3-2 0-.9.7-1.5 1.5-1.5 1 0 1.5 1.5 1.5 3.5Zm0 0c1.8 0 3-.8 3-2 0-.9-.7-1.5-1.5-1.5-1 0-1.5 1.5-1.5 3.5Z"/></svg>
            <span class="label">礼物卡</span>
          </router-link>
          <router-link v-if="store.loggedIn" class="nav-wishlist" to="/wishlist">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.4" aria-hidden="true"><path d="m8 1.8 1.9 3.9 4.3.6-3.1 3 .7 4.3L8 11.6l-3.8 2 .7-4.3-3.1-3 4.3-.6Z"/></svg>
            <span class="label">愿望单</span>
            <span class="count">{{ store.wishlistCount }}</span>
          </router-link>
          <router-link v-if="store.loggedIn" class="nav-cart" to="/cart">
            <svg viewBox="0 0 16 16" width="14" height="14" fill="currentColor" aria-hidden="true"><path d="M.5 1h2l.3 1.6h12.2l-1.6 6H4.3l.5 2h8.7v1.3H4.3a1 1 0 0 1-1-.8L1.7 2.3H.5V1Z"/><circle cx="5.5" cy="13.5" r="1.3"/><circle cx="12" cy="13.5" r="1.3"/></svg>
            <span class="label">购物车</span>
            <span class="count">{{ store.cartCount }}</span>
          </router-link>
        </div>
      </div>
    </div>

    <!-- ====================== 手机端（参照 Steam 手机版头部） ====================== -->
    <div class="m-header">
      <div class="m-bar">
        <div class="m-left">
          <a v-if="showBack" class="m-icon-btn" href="javascript:void(0)" aria-label="返回" @click="goBack">
            <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M15 5 8 12l7 7"/></svg>
          </a>
          <router-link v-else-if="store.loggedIn" class="m-icon-btn" to="/cart" aria-label="购物车">
            <svg viewBox="0 0 16 16" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round"><path d="M.8 1.2h1.9l.3 1.6h12l-1.6 6H4.3l.5 2h8.7v1.3H4.3a1 1 0 0 1-1-.8L1.9 2.5H.8V1.2Z"/><circle cx="5.5" cy="13.5" r="1.1"/><circle cx="12" cy="13.5" r="1.1"/></svg>
            <span v-if="store.cartCount" class="badge">{{ store.cartCount }}</span>
          </router-link>
        </div>

        <!-- 搜索条：平时显示品牌 logo，点击放大镜后变为输入框 -->
        <div class="m-search" :class="{ open: searchOpen }">
          <router-link v-if="!searchOpen" class="m-logo" to="/" aria-label="DopaSteam 主页">
            <BrandLogo :size="15" />
          </router-link>
          <input v-else ref="mSearchInput" v-model="keyword" type="search" placeholder="搜索商店" aria-label="搜索商店" @keydown.enter="doSearch" />
          <button type="button" class="m-search-btn" :aria-label="searchOpen ? '搜索' : '打开搜索'" @click="onMobileSearch">
            <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 5 5"/></svg>
          </button>
        </div>

        <template v-if="!store.loggedIn">
          <router-link class="global-action-link m-login" :to="{ path: '/login', query: { redirect: route.fullPath } }">登录</router-link>
          <div ref="mLangRef" class="pulldown" :class="{ open: openMenu === 'lang' }">
            <a class="global-action-link pulldown-link" href="javascript:void(0)" :aria-expanded="openMenu === 'lang'" @click="toggleMenu('lang')">语言
              <svg viewBox="0 0 12 12" width="9" height="9" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
            </a>
            <transition name="drop">
              <div v-if="openMenu === 'lang'" class="popup lang-popup m-lang-popup">
                <LangMenu :languages="languages" :current-lang="currentLang" @pick="pickLang" />
              </div>
            </transition>
          </div>
        </template>
        <template v-else>
          <div ref="mAccountRef" class="m-account">
            <a class="m-icon-btn" href="javascript:void(0)" aria-label="帐户菜单" aria-haspopup="menu" :aria-expanded="openMenu === 'account'" @click="toggleMenu('account')">
              <svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><circle cx="12" cy="5" r="2"/><circle cx="12" cy="12" r="2"/><circle cx="12" cy="19" r="2"/></svg>
            </a>
            <div class="account" :class="{ open: openMenu === 'account' }">
              <div class="player-avatar" role="button" aria-label="帐户菜单" aria-haspopup="menu" :aria-expanded="openMenu === 'account'" @click="toggleMenu('account')"><img :src="store.user?.avatar || '/avatar-default.svg'" alt="帐户" /></div>
              <transition name="drop">
                <div v-if="openMenu === 'account'" class="popup account-popup m-account-popup">
                  <AccountMenu :display-name="displayName" :languages="languages" :current-lang="currentLang"
                               @close="openMenu = ''" @pick-lang="pickLang" @logout="doLogout" />
                </div>
              </transition>
            </div>
          </div>
        </template>
      </div>

      <div class="m-links">
        <button type="button" class="m-link" :aria-expanded="mobileMenuOpen" @click="$emit('update:mobileMenuOpen', !mobileMenuOpen)">菜单
          <svg viewBox="0 0 12 12" width="10" height="10" fill="currentColor"><path d="M5.81 6.36 8.51 3.66l1.18 1.18-3.88 3.88-3.88-3.88 1.18-1.18 2.7 2.7Z"/></svg>
        </button>
        <router-link v-if="store.loggedIn" class="m-link" to="/wishlist">愿望单</router-link>
        <router-link v-if="store.loggedIn" class="m-link" to="/giftcards">礼物卡</router-link>
        <router-link v-if="store.loggedIn" class="m-link" to="/library">游戏库</router-link>
        <router-link v-if="!store.loggedIn" class="m-link" to="/register">创建帐户</router-link>
      </div>
    </div>

    <!-- 手机端：顶部下拉的站点菜单（“菜单 ▾” 与底部标签栏 ☰ 共用） -->
    <transition name="fade">
      <div v-if="mobileMenuOpen" class="sheet-mask" @click="$emit('update:mobileMenuOpen', false)"></div>
    </transition>
    <transition name="sheet">
      <div v-if="mobileMenuOpen" class="sheet">
        <div class="sheet-head">
          <BrandLogo :size="16" />
          <button type="button" class="sheet-close" aria-label="关闭菜单" @click="$emit('update:mobileMenuOpen', false)">
            <svg viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M3 3l10 10M13 3 3 13"/></svg>
          </button>
        </div>
        <div class="sheet-body">
          <router-link class="sheet-link strong" to="/">商店首页</router-link>
          <a class="sheet-link" href="javascript:void(0)">社区</a>
          <a class="sheet-link" href="javascript:void(0)">关于</a>
          <a class="sheet-link" href="javascript:void(0)">客服</a>
          <a class="install-btn" href="javascript:void(0)" @click.prevent>
            <svg class="ico" viewBox="0 0 16 16" width="14" height="14" fill="currentColor" aria-hidden="true"><path d="M8 1a3 3 0 1 1 0 6 3 3 0 0 1 0-6Zm0 7.2c.4 0 .7.3.7.7v3.1l1.6-1.6a.7.7 0 0 1 1 1l-2.8 2.8a.7.7 0 0 1-1 0L4.7 11.3a.7.7 0 1 1 1-1l1.6 1.6V8.9c0-.4.3-.7.7-.7ZM2 13.2h12a.7.7 0 0 1 0 1.4H2a.7.7 0 0 1 0-1.4Z"/></svg>
            <span>安装 Steam</span>
          </a>
          <div class="sheet-sep"></div>

          <template v-if="!store.loggedIn">
            <router-link class="sheet-link strong" :to="{ path: '/login', query: { redirect: route.fullPath } }">登录</router-link>
            <router-link class="sheet-link" to="/register">创建帐户</router-link>
          </template>
          <template v-else>
            <router-link class="sheet-link" to="/wishlist">愿望单 <span class="count">{{ store.wishlistCount }}</span></router-link>
            <router-link class="sheet-link" to="/cart">购物车 <span class="count">{{ store.cartCount }}</span></router-link>
            <router-link class="sheet-link" to="/library">我的游戏库</router-link>
            <router-link class="sheet-link" to="/account/orders">购买记录</router-link>
            <router-link class="sheet-link" to="/giftcards">礼物卡与钱包</router-link>
            <a class="sheet-link" href="javascript:void(0)" @click="doLogout">退出帐户</a>
          </template>
          <div class="sheet-sep"></div>

          <div v-for="m in menus" :key="m.label" class="sheet-group">
            <div class="sheet-group-title">{{ m.label }}</div>
            <div class="sheet-chips">
              <template v-for="(it, i) in m.items" :key="i">
                <router-link v-if="it.to" class="sheet-chip" :to="it.to">{{ it.t }}</router-link>
                <a v-else class="sheet-chip muted" href="javascript:void(0)">{{ it.t }}</a>
              </template>
            </div>
          </div>
        </div>
      </div>
    </transition>
  </header>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { api } from '../api'
import { canHover } from '../composables/useMobile'
import BrandLogo from './BrandLogo.vue'
import LangMenu from './LangMenu.vue'
import AccountMenu from './AccountMenu.vue'

const props = defineProps({ mobileMenuOpen: { type: Boolean, default: false } })
const emit = defineEmits(['update:mobileMenuOpen'])

const store = useUserStore()
const route = useRoute()
const router = useRouter()
const openMenu = ref('')
const keyword = ref(route.query.term ? String(route.query.term) : '')
const genres = ref([])
const searchOpen = ref(false)
const mSearchInput = ref(null)
// 桌面端 / 手机端的菜单容器，用于“点击外部关闭”判断
const langRef = ref(null)
const accountRef = ref(null)
const mLangRef = ref(null)
const mAccountRef = ref(null)
const navRef = ref(null)

// 语言下拉（与 Steam 头部的语言菜单一致，当前仅做展示切换）
const languages = ['简体中文', '英语', '繁体中文', '日语', '韩语']
const currentLang = ref('简体中文')
function pickLang(l) { currentLang.value = l; openMenu.value = '' }

const displayName = computed(() => store.user?.name || store.user?.username || '')

// 手机端：子页面左上角显示返回箭头（参照 Steam 手机版购物车页）
const BACK_PATHS = ['/cart', '/wishlist', '/library', '/account/orders']
const showBack = computed(() => BACK_PATHS.includes(route.path))
function goBack() { window.history.length > 1 ? router.back() : router.push('/') }

// 点击同一个按钮收起，点击另一个按钮切换
function toggleMenu(name) {
  openMenu.value = openMenu.value === name ? '' : name
}

// 第二行导航（桌面端）：悬停展开；触屏端没有悬停，点击切换
let navOpenedAt = 0
function onNavEnter(label) { navOpenedAt = Date.now(); openMenu.value = label }
function onNavLeave() { openMenu.value = '' }
function onNavClick(label) {
  if (canHover()) { openMenu.value = label; return }
  // 触屏端点击时浏览器会先模拟一次 mouseenter 刚把菜单打开，此时不要立刻收起
  if (openMenu.value === label && Date.now() - navOpenedAt < 500) return
  openMenu.value = openMenu.value === label ? '' : label
}

// 手机端搜索：点放大镜展开输入框；再点一次有内容则搜索，无内容则收起
async function onMobileSearch() {
  if (!searchOpen.value) {
    searchOpen.value = true
    await nextTick()
    mSearchInput.value?.focus()
    return
  }
  if (keyword.value.trim()) doSearch()
  else searchOpen.value = false
}

// 手机端菜单面板打开时锁定页面滚动
watch(() => props.mobileMenuOpen, (v) => { document.body.style.overflow = v ? 'hidden' : '' })

// 点击下拉外部或按 Esc 时关闭
// 注意用 composedPath() 而不是 contains(e.target)：点击菜单项导致该项被重新渲染移除后，
// 事件冒泡到 document 时 target 已脱离 DOM，用 contains 会被误判成“外部点击”
function onDocClick(e) {
  if (!openMenu.value) return
  const path = typeof e.composedPath === 'function' ? e.composedPath() : [e.target]
  const isClickMenu = openMenu.value === 'lang' || openMenu.value === 'account'
  const inside = isClickMenu
    ? [langRef.value, accountRef.value, mLangRef.value, mAccountRef.value].some((el) => el && path.includes(el))
    : !!navRef.value && path.includes(navRef.value)
  if (!inside) openMenu.value = ''
}
function onKeydown(e) {
  if (e.key === 'Escape') { openMenu.value = ''; emit('update:mobileMenuOpen', false) }
}
onMounted(() => {
  document.addEventListener('click', onDocClick)
  document.addEventListener('keydown', onKeydown)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', onDocClick)
  document.removeEventListener('keydown', onKeydown)
  document.body.style.overflow = ''
})

// 路由切换时收起所有菜单
watch(() => route.fullPath, () => { openMenu.value = ''; searchOpen.value = false; emit('update:mobileMenuOpen', false) })

const menus = computed(() => [
  { label: '浏览', items: [
    { t: '所有游戏', to: '/search' },
    { t: '免费游玩', to: '/search?free=1' },
    { t: '特惠', to: '/search?discount=1' },
    { t: '即将推出', to: '/search?sort=release' },
    { t: '热门新品', to: '/search?sort=release' },
  ] },
  { label: '推荐', items: [
    { t: '热销商品', to: '/search?sort=reviews' },
    { t: '折扣最高的', to: '/search?discount=1&sort=discount' },
    { t: '探索队列', to: '/' },
    { t: '为您推荐', to: '/' },
  ] },
  { label: '类别', items: genres.value.length ? genres.value.slice(0, 14).map((g) => ({ t: g, to: `/search?genre=${encodeURIComponent(g)}` })) : [{ t: '加载中...' }] },
  { label: '硬件', items: [
    { t: 'Steam Deck' }, { t: 'Valve Index VR 头戴设备' }, { t: 'Steam 控制器' }, { t: 'Steam 声卡' },
  ] },
  { label: '畅玩方式', items: [
    { t: '单人', to: '/search?tag=单人' }, { t: '多人', to: '/search?tag=多人' }, { t: '在线合作', to: '/search?tag=在线合作' },
    { t: '本地合作', to: '/search?tag=本地合作' }, { t: '在线 PvP', to: '/search?tag=在线PvP' },
  ] },
  { label: '特别栏目', items: [
    { t: '礼物卡', to: '/giftcards' }, { t: '愿望单', to: '/wishlist' }, { t: '购物车', to: '/cart' }, { t: '我的游戏库', to: '/library' }, { t: '购买记录', to: '/account/orders' },
  ] },
])

watch(() => route.query.term, (v) => { keyword.value = v ? String(v) : '' })

async function loadFilters() {
  try {
    const res = await api.filters()
    if (res.code === 200) genres.value = res.data.genres || []
  } catch (e) { /* 忽略 */ }
}
loadFilters()

function doSearch() {
  const term = keyword.value.trim()
  openMenu.value = ''
  searchOpen.value = false
  router.push({ path: '/search', query: term ? { term } : {} })
}

async function doLogout() {
  openMenu.value = ''
  emit('update:mobileMenuOpen', false)
  await store.logout()
  router.push('/')
}
</script>

<style scoped>
.global-header { background: var(--header-bg); color: #dcdedf; position: relative; z-index: 1000; }
.content { width: var(--page-width); max-width: 100%; margin: 0 auto; position: relative; }

/* 下拉展开动画 */
.drop-enter-active, .drop-leave-active { transition: opacity .12s ease, transform .12s ease; }
.drop-enter-from, .drop-leave-to { opacity: 0; transform: translateY(-4px); }
.fade-enter-active, .fade-leave-active { transition: opacity .18s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* ---------- 桌面端第一行 ---------- */
.gh-top { height: 104px; position: relative; z-index: 1001; }
.gh-top .content { height: 104px; }
.logo { position: absolute; left: 0; top: 30px; height: 44px; display: flex; align-items: center; }
.logo:hover { opacity: .9; }
/* 字标比 STEAM 长，主导航相应右移 */
.supernav { position: absolute; left: 254px; top: 0; display: flex; }
.menuitem { display: block; position: relative; padding: 45px 7px 7px; line-height: 16px; font-size: 16px; font-weight: 500;
  text-transform: uppercase; color: #dcdedf; white-space: nowrap; }
.menuitem:hover { color: #fff; }
.menuitem.supernav_active { color: #1a9fff; }
.menuitem.supernav_active::after { content: ''; display: block; width: 100%; height: 2.5px; background: #1a9fff; border-radius: 3px; margin-top: 2px; }

.global-actions { position: absolute; right: 0; top: 6px; height: 24px; line-height: 24px; font-size: 11px; color: #b8b6b4;
  display: flex; align-items: center; }
.global-action-link { color: #b8b6b4; padding: 0 4px; display: inline-block; }
.global-action-link:hover { color: #fff; }
.sep { color: #b8b6b4; padding: 0 2px; }
.install-btn { display: inline-flex; align-items: center; height: 24px; padding: 0 9px 0 10px; margin-right: 3px; background: #5c7e10;
  color: #e5e4dc; font-size: 11px; border-radius: 2px; }
.install-btn:hover { background: #6c9018; color: #fff; }
.install-btn .ico { margin-right: 8px; }
.pulldown { position: relative; height: 24px; display: flex; align-items: center; }
.pulldown-link { display: inline-flex; align-items: center; gap: 4px; padding: 0 5px 0 4px; }
.pulldown.open .pulldown-link { color: #fff; }
.lang-popup { right: 0; min-width: 130px; }

/* 登录后：铃铛 + 用户名下拉 + 头像（顺序与 Steam 一致） */
.bell { width: 46px; height: 24px; background: #3d4450; display: flex; align-items: center; justify-content: center; color: #fff; border-radius: 2px; margin-right: 4px; }
.bell:hover { background: #4b5563; color: #fff; }
.account { height: 24px; display: flex; align-items: center; position: relative; }
.account-btn { display: flex; align-items: center; height: 24px; padding: 0 6px 0 8px; margin-right: 8px; color: #b8b6b4; font-size: 12px;
  background: transparent; border: 1px solid transparent; border-radius: 2px; }
.account.open .account-btn { color: #fff; background: #3d4450; border-color: rgba(255,255,255,.25); }
.account-btn:hover { color: #fff; }
.username { max-width: 250px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.account .caret { margin-left: 6px; opacity: .8; }
.player-avatar { width: 34px; height: 34px; padding: 1px; flex: none; background: linear-gradient(to bottom, rgba(83,164,196,1) 5%, rgba(69,128,151,1) 95%); }
.player-avatar img { width: 32px; height: 32px; display: block; }

/* 账户菜单：从用户名按钮正下方展开，右边缘与头像对齐 */
.account-popup { right: -42px; top: 26px; margin-top: 0; padding: 14px 0 6px; min-width: 262px; }

/* ---------- 桌面端第二行 ---------- */
.store-nav { height: 46px; background: #1b2838; position: sticky; top: 0; z-index: 900; box-shadow: 0 2px 2px rgba(0,0,0,.2); }
.store-nav .content { height: 46px; display: flex; align-items: center; justify-content: space-between; }
.nav-items { display: flex; align-items: center; height: 46px; }
.nav-item { position: relative; height: 46px; display: flex; align-items: center; }
.nav-item:first-child { margin-left: -8px; }
.nav-btn { height: 46px; padding: 0 10px; display: flex; align-items: center; gap: 5px; font-size: 13px; color: #fff; background: none; border: 0;
  cursor: pointer; text-shadow: 1px 1px 1px rgba(0,0,0,.5); font-family: var(--font); white-space: nowrap; }
.nav-btn svg { display: block; }
.nav-item.open .nav-btn { background: rgba(255,255,255,.08); }
.nav-popup { left: 0; top: 46px; margin-top: 0; }

.nav-right { display: flex; align-items: center; gap: 14px; min-width: 0; }
.search-form { width: 480px; height: 34px; background: rgba(255,255,255,.125); border-radius: 2px; display: flex; flex: none; }
.search-form input { flex: 1; min-width: 0; background: transparent; border: 1px solid rgba(255,255,255,.14); border-radius: 2px 0 0 2px;
  padding: 0 10px; font-size: 13px; color: #fff; font-family: var(--font); outline: none; }
.search-form input::placeholder { color: rgba(255,255,255,.55); }
.search-form input::-webkit-search-cancel-button { display: none; }
.search-form button { width: 34px; height: 34px; border: 0; border-radius: 0 1px 1px 0; background: #1a9fff; color: #fff; display: flex; align-items: center;
  justify-content: center; cursor: pointer; padding: 0; }
.search-form button:hover { background: #3db2ff; }

/* 导航行右侧：愿望单 / 购物车（登录后显示，与 Steam 一致） */
.nav-wishlist, .nav-cart { display: flex; align-items: center; gap: 6px; height: 34px; color: #fff; font-size: 13px; font-weight: 500;
  white-space: nowrap; text-shadow: 1px 1px 1px rgba(0,0,0,.5); }
.nav-wishlist { padding: 0 6px; }
.nav-gift { color: #67c1f5 !important; }
.nav-wishlist:hover { color: #fff; }
.nav-wishlist .count { color: #dfe3e6; }
.nav-cart { padding: 0 14px; background: #1a9fff; border-radius: 2px; text-shadow: none; }
.nav-cart:hover { background: #3db2ff; color: #fff; }

/* ---------- 手机端头部 ---------- */
.m-header { display: none; }
.m-bar { display: flex; align-items: center; gap: 6px; padding: 8px 8px; }
.m-left { width: 40px; flex: none; display: flex; }
.m-icon-btn { position: relative; width: 40px; height: 40px; display: flex; align-items: center; justify-content: center; color: #dcdedf; flex: none; }
.m-icon-btn .badge { position: absolute; top: 2px; right: 2px; min-width: 16px; height: 16px; padding: 0 4px; border-radius: 8px; background: #c74c4c;
  color: #fff; font-size: 10px; line-height: 16px; text-align: center; }
.m-search { flex: 1; min-width: 0; height: 40px; background: #2a2e39; border-radius: 4px; display: flex; align-items: center; padding: 0 4px 0 10px; }
.m-logo { display: flex; align-items: center; flex: 1; min-width: 0; color: #8f98a0; }
.m-search input { flex: 1; min-width: 0; background: transparent; border: 0; outline: none; color: #fff; font-size: 16px; font-family: var(--font); }
.m-search input::placeholder { color: #8f98a0; }
.m-search input::-webkit-search-cancel-button { display: none; }
.m-search-btn { width: 40px; height: 40px; flex: none; display: flex; align-items: center; justify-content: center; background: none; border: 0; color: #8f98a0; cursor: pointer; }
.m-login { font-size: 13px; padding: 0 4px; }
.m-account { display: flex; align-items: center; flex: none; }
.m-account-popup { right: 0; top: 46px; }
.m-lang-popup { right: -4px; top: 30px; }
.m-header .account { height: 40px; cursor: pointer; }
.m-header .player-avatar { width: 40px; height: 40px; padding: 2px; }
.m-header .player-avatar img { width: 36px; height: 36px; }
.m-links { display: flex; justify-content: center; gap: 30px; padding: 4px 8px 10px; }
.m-link { display: inline-flex; align-items: center; gap: 5px; background: none; border: 0; padding: 4px 0; color: #dcdedf; font-size: 14px; font-family: var(--font); cursor: pointer; }
.m-link:hover { color: #fff; }

/* ---------- 手机端菜单面板 ---------- */
.sheet-mask { position: fixed; inset: 0; background: rgba(0,0,0,.55); z-index: 1900; }
.sheet { position: fixed; top: 0; left: 0; right: 0; max-height: 85vh; overflow-y: auto; background: #171d25; z-index: 2000;
  border-radius: 0 0 8px 8px; box-shadow: 0 8px 24px rgba(0,0,0,.6); }
.sheet-head { display: flex; align-items: center; justify-content: space-between; padding: 8px 8px 8px 16px; border-bottom: 1px solid rgba(255,255,255,.1); }
.sheet-close { width: 40px; height: 40px; background: none; border: 0; color: #b8b6b4; cursor: pointer; display: flex; align-items: center; justify-content: center; }
.sheet-close:hover { color: #fff; }
.sheet-body { padding: 4px 12px 20px; }
.sheet-link { display: flex; align-items: center; padding: 11px 4px; color: #dcdedf; font-size: 15px; line-height: 20px; }
.sheet-link:hover { color: #fff; }
.sheet-link.strong { color: #fff; font-weight: 500; }
.sheet-link .count { color: #67c1f5; margin-left: 6px; }
.sheet .install-btn { display: inline-flex; margin: 2px 4px; height: 28px; font-size: 12px; }
.sheet-sep { height: 1px; background: rgba(255,255,255,.1); margin: 8px 0; }
.sheet-group { margin-top: 8px; }
.sheet-group-title { padding: 6px 4px; font-size: 11px; color: #8f98a0; text-transform: uppercase; letter-spacing: .5px; }
.sheet-chips { display: flex; flex-wrap: wrap; gap: 8px; }
.sheet-chip { padding: 7px 12px; background: rgba(255,255,255,.08); border-radius: 14px; color: #dcdedf; font-size: 13px; line-height: 16px; }
.sheet-chip:hover { background: rgba(255,255,255,.16); color: #fff; }
.sheet-chip.muted { color: #8f98a0; cursor: default; }
.sheet-enter-active, .sheet-leave-active { transition: transform .22s ease; }
.sheet-enter-from, .sheet-leave-to { transform: translateY(-100%); }

/* 中等宽度：搜索框收窄，愿望单/购物车只留图标 */
@media (max-width: 1250px) {
  .search-form { width: 320px; }
}
@media (max-width: 1060px) {
  .nav-wishlist .label, .nav-cart .label { display: none; }
  .nav-cart { padding: 0 10px; }
  .nav-wishlist { padding: 0 8px; }
}

/* 手机 / 小平板：切换为手机版头部 */
@media (max-width: 900px) {
  .gh-top, .store-nav { display: none; }
  .m-header { display: block; position: relative; z-index: 1001; }
}
</style>
