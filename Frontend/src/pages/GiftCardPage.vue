<template>
  <div class="giftcard-page">
    <div class="gc-banner">
      <div class="page_content banner-inner">
        <div>
          <h1>Steam 礼物卡</h1>
          <p>用 Steam 礼物卡送出更多游戏。现在您可以通过数字礼物卡向好友或家人的 Steam 钱包直接送礼。</p>
        </div>
        <div class="wallet-pill">
          <span class="w-label">我的钱包余额</span>
          <strong class="w-value">{{ formatPrice(walletBalance) }}</strong>
          <router-link class="w-link" to="/">去商店选购游戏 ›</router-link>
        </div>
      </div>
    </div>

    <div class="page_content gc-body">
      <div class="gc-tabs" role="tablist">
        <button type="button" :class="{ active: tab === 'buy' }" @click="switchTab('buy')">购买礼物卡</button>
        <button type="button" :class="{ active: tab === 'received' }" @click="switchTab('received')">
          收到的礼物卡<span v-if="pendingReceivedCount" class="tab-badge">{{ pendingReceivedCount }}</span>
        </button>
        <button type="button" :class="{ active: tab === 'sent' }" @click="switchTab('sent')">发出的礼物卡</button>
      </div>

      <div v-if="notice" class="notice-ok" role="status">{{ notice }}<button type="button" @click="notice = ''">✕</button></div>
      <div v-if="pageError" class="notice-err" role="alert">{{ pageError }}<button type="button" @click="pageError = ''">✕</button></div>

      <!-- ==================== 购买礼物卡（三步流程） ==================== -->
      <template v-if="tab === 'buy'">
        <!-- 步骤条：选择金额 -> 选择好友 -> 完成购买（与官方一致） -->
        <ol class="steps" aria-label="购买流程">
          <li v-for="s in stepDefs" :key="s.n" :class="{ active: !bought && step === s.n, done: bought || step > s.n }" @click="goStep(s.n)">
            <span class="s-num">{{ s.n }}</span>
            <span class="s-label">{{ s.label }}</span>
          </li>
        </ol>

        <!-- 购买成功结果 -->
        <div v-if="bought" class="done-box">
          <h2>购买完成，礼物卡已发出！</h2>
          <p class="done-sub">数字礼物卡已立即交付给 {{ bought.recipientName }}（{{ recipientUsernameOf(bought) }}），对方接收后金额将直接进入其钱包。</p>
          <div class="done-layout">
            <div class="done-visual">
              <GiftCardVisual :amount="bought.amount" :recipient="bought.recipientName" :message="bought.message" :sender="bought.buyerName" />
            </div>
            <div class="done-meta">
              <div class="kv"><span>礼物卡编号</span><strong class="mono">{{ bought.cardNo }}</strong></div>
              <div class="kv"><span>面额</span><strong>{{ formatPrice(bought.amount) }}</strong></div>
              <div class="kv"><span>接收人</span><strong>{{ bought.recipientName }}</strong></div>
              <div class="kv"><span>接收有效期至</span><span>{{ bought.expireTime }}</span></div>
              <div class="kv"><span>状态</span><span class="st st-1">待对方接收</span></div>
              <div class="done-actions">
                <button type="button" class="btn btn_green_steamui btn_medium" @click="goList('sent')"><span>查看发出的礼物卡</span></button>
                <button type="button" class="btn btnv6_grey_black btn_medium" @click="resetWizard"><span>再送一张</span></button>
              </div>
            </div>
          </div>
        </div>

        <!-- 第 1 步：选择金额 -->
        <div v-else-if="step === 1" class="panel">
          <h2 class="panel-title">选择数字礼物卡金额：</h2>
          <div class="denom-grid">
            <button v-for="d in denominations" :key="d" type="button" class="denom-item" :class="{ selected: Number(amount) === d }" @click="chooseAmount(d)">
              <GiftCardVisual :amount="d" :show-message="false" compact />
              <span class="denom-btn">选择 ¥{{ d }} 礼物卡</span>
            </button>
          </div>
        </div>

        <!-- 第 2 步：选择好友 + 写祝福 -->
        <div v-else-if="step === 2" class="two-col">
          <div class="panel form-panel">
            <h2 class="panel-title">选择好友</h2>
            <label class="fld-label" for="recipientInput">接收人的登录账号或昵称</label>
            <input id="recipientInput" v-model="recipientQuery" class="txt-input" type="text" placeholder="输入账号搜索，或直接填写对方登录账号"
                   autocomplete="off" maxlength="50" @input="onRecipientInput" />
            <div v-if="selectedUser" class="picked-user">
              <span class="avatar">{{ avatarText(selectedUser) }}</span>
              <div class="pu-txt"><strong>{{ selectedUser.name }}</strong><span>@{{ selectedUser.username }}</span></div>
              <button type="button" class="link-btn" @click="clearPicked">重选</button>
            </div>
            <div class="candidate-box">
              <div class="cand-head">{{ recipientQuery.trim() && !selectedUser ? '匹配用户（点击选择）' : '选择好友（可直接点击或输入账号）' }}</div>
              <div v-if="!candidates.length" class="cand-empty">没有匹配的用户</div>
              <button v-for="u in candidates" :key="u.id" type="button" class="cand-row"
                      :class="{ active: selectedUser && selectedUser.id === u.id }" @click="pickUser(u)">
                <span class="avatar">{{ avatarText(u) }}</span>
                <span class="c-name">{{ u.name }}</span>
                <span class="c-uname">@{{ u.username }}</span>
              </button>
            </div>

            <div class="fld-row">
              <label class="fld-label" for="msgInput">礼物消息（祝福语）</label>
              <span class="counter">{{ (message || '').length }}/200</span>
            </div>
            <textarea id="msgInput" v-model="message" class="msg-area" rows="4" maxlength="200" placeholder="写下一句祝福，例如：生日快乐，愿你游戏愉快！"></textarea>
            <div class="quick-msg">
              <button v-for="m in quickMessages" :key="m" type="button" @click="message = m">{{ m }}</button>
            </div>

            <p class="hint">数字礼物卡会在完成购买后立即交付，无法安排交付时间。</p>
            <div class="btn-row">
              <button type="button" class="btn btnv6_grey_black btn_medium" @click="step = 1"><span>上一步</span></button>
              <button type="button" class="btn btn_green_steamui btn_medium" :disabled="!effectiveUsername" @click="toPayStep"><span>下一步：完成购买</span></button>
            </div>
          </div>
          <div class="panel preview-col">
            <h3 class="sub-title">礼物卡预览</h3>
            <GiftCardVisual :amount="amount" :recipient="previewRecipientName" :message="previewMessage" :sender="myName" />
            <p class="preview-tip">对方收到的卡片样式如上，资金最终存入其钱包余额。</p>
          </div>
        </div>

        <!-- 第 3 步：完成购买 -->
        <div v-else class="two-col">
          <div class="panel form-panel">
            <h2 class="panel-title">完成购买</h2>
            <div class="summary-lines">
              <div class="s-line"><span>商品</span><strong>Steam 数字礼物卡（{{ formatPrice(amount) }}）</strong></div>
              <div class="s-line"><span>收礼人</span><span>{{ previewRecipientName }}</span></div>
              <div class="s-line"><span>祝福语</span><span>{{ previewMessage }}</span></div>
              <div class="s-line"><span>付款方式</span>
                <select v-model="payMethod" class="pay-select" aria-label="礼物卡支付方式">
                  <option value="wechat">微信支付</option>
                  <option value="alipay">支付宝</option>
                  <option value="unionpay">银联卡</option>
                  <option value="card">Visa / MasterCard 信用卡</option>
                </select>
              </div>
              <div class="s-line total"><span>合计</span><strong class="total-val">{{ formatPrice(amount) }}</strong></div>
            </div>
            <p class="hint">注：与 Steam 官方规则一致，数字礼物卡不能使用钱包余额购买，需通过上方在线支付方式付款。</p>
            <label class="agree-line">
              <input v-model="agreed" type="checkbox" />
              <span>我同意<a href="javascript:void(0)" @click.prevent>《Steam 订户协议》</a>中的条款</span>
            </label>
            <div class="btn-row">
              <button type="button" class="btn btnv6_grey_black btn_medium" :disabled="buying" @click="step = 2"><span>上一步</span></button>
              <button type="button" class="btn btn_green_steamui btn_medium big-btn" :disabled="buying" @click="buyAndSend">
                <span>{{ buying ? '正在购买并发送...' : '购买并立即发送 ' + formatPrice(amount) }}</span>
              </button>
            </div>
          </div>
          <div class="panel preview-col">
            <h3 class="sub-title">即将发送的礼物卡</h3>
            <GiftCardVisual :amount="amount" :recipient="previewRecipientName" :message="previewMessage" :sender="myName" />
          </div>
        </div>

        <!-- 常见问题（参照 Steam 官方礼物卡 FAQ） -->
        <section class="faq">
          <h2>常见问题</h2>
          <details v-for="f in faqs" :key="f.q">
            <summary>{{ f.q }}</summary>
            <p>{{ f.a }}</p>
          </details>
        </section>
      </template>

      <!-- ==================== 收到的礼物卡 ==================== -->
      <div v-else-if="tab === 'received'" class="list-panel">
        <p class="list-desc">好友送给您的礼物卡在这里接收。接收后，金额会立即存入您的钱包余额，可在购买游戏结算时选择“钱包余额”支付。</p>
        <div v-if="loadingList" class="empty">加载中...</div>
        <div v-else-if="!receivedList.length" class="empty">
          <p>您还没有收到礼物卡。</p>
          <button type="button" class="btn btnv6_lightblue_blue btn_medium" @click="switchTab('buy')"><span>购买一张送给好友</span></button>
        </div>
        <div v-else class="card-list">
          <div v-for="c in receivedList" :key="c.id" class="card-row">
            <div class="cr-art"><GiftCardVisual :amount="c.amount" compact :show-message="false" /></div>
            <div class="cr-info">
              <div class="cr-title">来自 <strong>{{ c.buyerName }}</strong> 的礼物卡 <span class="st" :class="'st-' + c.status">{{ statusText(c.status) }}</span></div>
              <p class="cr-msg">“{{ c.message }}”</p>
              <div class="cr-meta">编号 <span class="mono">{{ c.cardNo }}</span> · 发送于 {{ c.payTime }}</div>
              <div v-if="c.status === 1" class="cr-meta">请于 {{ c.expireTime }} 前接收，逾期未接收将自动退款给购买人</div>
            </div>
            <div class="cr-actions">
              <template v-if="c.status === 1">
                <button type="button" class="btn btn_green_steamui btn_medium" :disabled="actingId === c.id" @click="acceptCard(c)">
                  <span>{{ actingId === c.id ? '处理中...' : '接收 ' + formatPrice(c.amount) }}</span>
                </button>
                <button v-if="confirmRejectId !== c.id" type="button" class="link-btn" @click="askReject(c.id)">退回</button>
                <button v-else type="button" class="link-btn danger" @click="rejectCard(c)">确认退回？</button>
              </template>
              <span v-else-if="c.status === 2" class="ok-txt">已充入您的钱包</span>
              <span v-else class="muted-txt">已退回购买人</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ==================== 发出的礼物卡 ==================== -->
      <div v-else class="list-panel">
        <p class="list-desc">这里记录您购买并送出的数字礼物卡。对方拒绝或 30 天未领取时，金额会退回您的钱包余额。</p>
        <div v-if="loadingList" class="empty">加载中...</div>
        <div v-else-if="!sentList.length" class="empty">
          <p>您还没有送出礼物卡。</p>
          <button type="button" class="btn btn_green_steamui btn_medium" @click="switchTab('buy')"><span>去送一张礼物卡</span></button>
        </div>
        <div v-else class="card-list">
          <div v-for="c in sentList" :key="c.id" class="card-row">
            <div class="cr-art"><GiftCardVisual :amount="c.amount" compact :show-message="false" /></div>
            <div class="cr-info">
              <div class="cr-title">送给 <strong>{{ c.recipientName }}</strong> <span class="st" :class="'st-' + c.status">{{ sentStatusText(c.status) }}</span></div>
              <p class="cr-msg">“{{ c.message }}”</p>
              <div class="cr-meta">编号 <span class="mono">{{ c.cardNo }}</span> · 面额 {{ formatPrice(c.amount) }}</div>
              <div v-if="c.status === 1" class="cr-meta">已交付，等待对方接收（有效期至 {{ c.expireTime }}）</div>
              <div v-if="c.status === 2 && c.acceptTime" class="cr-meta">对方已于 {{ c.acceptTime }} 接收</div>
            </div>
            <div class="cr-actions">
              <div v-if="c.status === 0" class="unpaid-box">
                <select v-model="payMethodMap[c.id]" class="pay-select small" aria-label="支付方式">
                  <option value="wechat">微信支付</option>
                  <option value="alipay">支付宝</option>
                  <option value="unionpay">银联卡</option>
                  <option value="card">银行卡</option>
                </select>
                <button type="button" class="btn btn_green_steamui btn_small" :disabled="actingId === c.id" @click="continuePay(c)">
                  <span>{{ actingId === c.id ? '支付中...' : '继续支付' }}</span>
                </button>
              </div>
              <span v-else-if="c.status === 3" class="muted-txt">已退回您的钱包</span>
              <span v-else class="muted-txt">{{ c.status === 2 ? '已入账对方钱包' : '已送达' }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { formatPrice } from '../utils/format'
import GiftCardVisual from '../components/GiftCardVisual.vue'

const store = useUserStore()

const stepDefs = [
  { n: 1, label: '选择金额' },
  { n: 2, label: '选择好友' },
  { n: 3, label: '完成购买' },
]
const quickMessages = ['生日快乐！愿你游戏愉快！', '感谢有你这个最佳队友！', '送你一份快乐，尽情享受游戏吧', '愿望单里的游戏，安排！']
const faqs = [
  { q: '购买数字礼物卡有任何限制吗？', a: '您无法使用现有的钱包余额来购买数字礼物卡，需通过微信、支付宝或银行卡完成支付。不能给自己发送礼物卡，请选择其他好友账号作为接收人。' },
  { q: '好友能用收到的数字礼物卡买什么？', a: '好友接收数字礼物卡后，资金将直接存入其钱包余额。对方可以在结算购买游戏时选择“钱包余额”作为支付方式。' },
  { q: '礼物卡多久交付给对方？', a: '数字礼物卡会在您完成购买后立即交付，无法安排交付时间。在“发出的礼物卡”中可以实时查看对方是否已接收。' },
  { q: '如果好友拒绝或超时未领取会怎样？', a: '接收有效期为 30 天。若好友选择退回或超过 30 天未领取，款项将自动退回您的钱包余额（可在“我的钱包余额”中查看）。' },
]

const tab = ref('buy')
const step = ref(1)
const denominations = ref([30, 60, 150, 300, 600])
const amount = ref(60)
const recipientQuery = ref('')
const selectedUser = ref(null)
const candidates = ref([])
const message = ref('祝你游戏愉快！')
const payMethod = ref('wechat')
const agreed = ref(false)
const buying = ref(false)
const bought = ref(null)
const notice = ref('')
const pageError = ref('')

const receivedList = ref([])
const sentList = ref([])
const loadingList = ref(false)
const actingId = ref(null)
const confirmRejectId = ref(null)
let confirmTimer = null
const payMethodMap = ref({})
let searchTimer = null

const myName = computed(() => store.user?.name || store.user?.username || '好友')
const walletBalance = computed(() => Number(store.user?.balance || 0))
const effectiveUsername = computed(() => selectedUser.value ? selectedUser.value.username : recipientQuery.value.trim())
const previewRecipientName = computed(() => selectedUser.value ? `${selectedUser.value.name}（${selectedUser.value.username}）` : (recipientQuery.value.trim() || ''))
const previewMessage = computed(() => (message.value || '').trim() || '祝你游戏愉快！')
const pendingReceivedCount = computed(() => receivedList.value.filter((c) => c.status === 1).length)

function statusText(s) {
  return { 0: '待支付', 1: '待接收', 2: '已入账钱包', 3: '已退回' }[s] || '未知'
}
function sentStatusText(s) {
  return { 0: '待支付', 1: '待对方接收', 2: '已被接收', 3: '已退回' }[s] || '未知'
}
function recipientUsernameOf(card) {
  return card.recipientName || ''
}
function avatarText(u) {
  return ((u.name || u.username || '?').trim())[0] || '?'
}

function chooseAmount(d) {
  amount.value = d
  step.value = 2
  loadCandidates()
}

function goStep(n) {
  if (bought.value) return
  if (n < step.value) step.value = n
  else if (n === 2 && amount.value) { step.value = 2; loadCandidates() }
  else if (n === 3) toPayStep()
}

function toPayStep() {
  if (!effectiveUsername.value) {
    pageError.value = '请先选择或输入接收人账号'
    return
  }
  pageError.value = ''
  step.value = 3
}

function resetWizard() {
  bought.value = null
  step.value = 1
  message.value = '祝你游戏愉快！'
  recipientQuery.value = ''
  selectedUser.value = null
  agreed.value = false
  pageError.value = ''
}

function switchTab(t) {
  tab.value = t
  pageError.value = ''
  if (t === 'buy') {
    loadReceived()
  } else if (t === 'received') {
    loadReceived()
  } else {
    loadSent()
  }
}
function goList(t) {
  bought.value = null
  tab.value = t
  loadSent()
}

async function loadCandidates() {
  try {
    const res = await api.giftCardRecipients(recipientQuery.value.trim())
    if (res && res.code === 200) candidates.value = res.data || []
  } catch (e) { /* 忽略 */ }
}
function onRecipientInput() {
  selectedUser.value = null
  clearTimeout(searchTimer)
  searchTimer = setTimeout(loadCandidates, 200)
}
function pickUser(u) {
  selectedUser.value = u
  recipientQuery.value = u.username
  loadCandidates()
}
function clearPicked() {
  selectedUser.value = null
  recipientQuery.value = ''
  loadCandidates()
}

async function buyAndSend() {
  if (buying.value) return
  if (!agreed.value) {
    pageError.value = '请先勾选同意《Steam 订户协议》中的条款。'
    return
  }
  buying.value = true
  pageError.value = ''
  try {
    const c = await api.giftCardCreate({
      amount: amount.value,
      recipientUsername: effectiveUsername.value,
      message: previewMessage.value,
    })
    if (!c || c.code !== 200 || !c.data) {
      throw new Error((c && c.msg) || '创建礼物卡订单失败')
    }
    const paid = await api.giftCardPay(c.data.id, payMethod.value)
    if (!paid || paid.code !== 200 || !paid.data) {
      throw new Error((paid && paid.msg) || '支付失败，请稍后重试')
    }
    bought.value = paid.data
    notice.value = ''
    await store.fetchMe()
    await Promise.all([loadReceived(), loadSent()])
  } catch (e) {
    pageError.value = (e && (e.msg || e.message)) || '购买失败，请稍后再试'
  } finally {
    buying.value = false
  }
}

async function loadReceived() {
  loadingList.value = true
  try {
    const res = await api.giftCardList('received')
    if (res && res.code === 200) receivedList.value = res.data || []
  } catch (e) { /* 忽略 */ } finally {
    loadingList.value = false
  }
}
async function loadSent() {
  loadingList.value = true
  try {
    const res = await api.giftCardList('sent')
    if (res && res.code === 200) sentList.value = res.data || []
  } catch (e) { /* 忽略 */ } finally {
    loadingList.value = false
  }
}

async function acceptCard(c) {
  if (actingId.value) return
  actingId.value = c.id
  pageError.value = ''
  try {
    const res = await api.giftCardAccept(c.id)
    if (res && res.code === 200) {
      await store.fetchMe()
      await loadReceived()
      notice.value = `已接收礼物卡，${formatPrice(c.amount)} 已存入您的钱包余额！`
    } else {
      pageError.value = (res && res.msg) || '接收失败'
    }
  } catch (e) {
    pageError.value = (e && (e.msg || e.message)) || '网络异常，请稍后再试'
  } finally {
    actingId.value = null
  }
}

function askReject(id) {
  confirmRejectId.value = id
  clearTimeout(confirmTimer)
  confirmTimer = setTimeout(() => { confirmRejectId.value = null }, 4000)
}
async function rejectCard(c) {
  if (actingId.value) return
  confirmRejectId.value = null
  actingId.value = c.id
  pageError.value = ''
  try {
    const res = await api.giftCardReject(c.id)
    if (res && res.code === 200) {
      await store.fetchMe()
      await loadReceived()
      notice.value = '已退回礼物卡，款项已退回给购买人。'
    } else {
      pageError.value = (res && res.msg) || '退回失败'
    }
  } catch (e) {
    pageError.value = (e && (e.msg || e.message)) || '网络异常，请稍后再试'
  } finally {
    actingId.value = null
  }
}

async function continuePay(c) {
  if (actingId.value) return
  actingId.value = c.id
  pageError.value = ''
  try {
    const pm = payMethodMap.value[c.id] || 'wechat'
    const res = await api.giftCardPay(c.id, pm)
    if (res && res.code === 200) {
      await loadSent()
      notice.value = `已完成支付，${formatPrice(c.amount)} 礼物卡已发送给 ${c.recipientName}。`
    } else {
      pageError.value = (res && res.msg) || '支付失败'
    }
  } catch (e) {
    pageError.value = (e && (e.msg || e.message)) || '网络异常，请稍后再试'
  } finally {
    actingId.value = null
  }
}

onMounted(async () => {
  await store.fetchMe()
  loadReceived()
  loadSent()
  loadCandidates()
})
</script>

<style scoped>
.giftcard-page { min-height: 600px; padding-bottom: 50px; }
.page_content { width: 980px; max-width: 100%; margin: 0 auto; padding-left: 16px; padding-right: 16px; }
.gc-banner { background: linear-gradient(100deg, #2a475e 0%, #1b2838 85%); border-bottom: 1px solid rgba(103,193,245,.18); }
.banner-inner { display: flex; justify-content: space-between; align-items: center; gap: 24px; padding-top: 24px; padding-bottom: 24px; }
.banner-inner h1 { font-size: 30px; color: #fff; font-weight: 500; margin-bottom: 8px; }
.banner-inner p { color: #b8bec4; font-size: 14px; line-height: 21px; max-width: 620px; margin: 0; }
.wallet-pill { background: rgba(0,0,0,.28); border: 1px solid rgba(103,193,245,.25); border-radius: 4px; padding: 12px 18px; min-width: 200px; display: flex; flex-direction: column; gap: 4px; }
.w-label { font-size: 12px; color: #8f98a0; }
.w-value { font-size: 24px; color: #66c0f4; font-weight: 600; }
.w-link { font-size: 12px; color: #67c1f5; }

.gc-tabs { display: flex; gap: 6px; margin-top: 20px; border-bottom: 1px solid rgba(255,255,255,.1); }
.gc-tabs button { background: rgba(255,255,255,.05); border: 0; border-radius: 3px 3px 0 0; color: #c6d4df; font-size: 14px; padding: 10px 20px; cursor: pointer; font-family: var(--font); display: inline-flex; align-items: center; gap: 6px; }
.gc-tabs button.active { background: #3a4f66; color: #fff; font-weight: 600; }
.gc-tabs button:hover { color: #fff; background: rgba(103,193,245,.18); }
.tab-badge { background: #1a9fff; color: #fff; border-radius: 10px; font-size: 11px; line-height: 18px; min-width: 18px; text-align: center; padding: 0 5px; }

.notice-ok, .notice-err { margin-top: 14px; padding: 10px 14px; border-radius: 3px; font-size: 13px; display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.notice-ok { background: rgba(92,139,29,.25); border: 1px solid #588a1b; color: #d2efa9; }
.notice-err { background: rgba(160,52,52,.25); border: 1px solid rgba(224,98,98,.5); color: #f5b8b8; }
.notice-ok button, .notice-err button { background: none; border: 0; color: inherit; cursor: pointer; }

.steps { list-style: none; padding: 0; margin: 22px 0 16px; display: flex; gap: 12px; counter-reset: s; }
.steps li { flex: 1; display: flex; align-items: center; gap: 10px; background: rgba(0,0,0,.25); border-bottom: 3px solid rgba(255,255,255,.12); padding: 12px 16px; color: #8f98a0; cursor: pointer; font-size: 15px; }
.steps li.active { color: #fff; border-bottom-color: #66c0f4; background: rgba(103,193,245,.14); }
.steps li.done { color: #d2efa9; border-bottom-color: #588a1b; }
.s-num { width: 24px; height: 24px; border-radius: 50%; background: rgba(255,255,255,.15); color: #fff; display: inline-flex; align-items: center; justify-content: center; font-size: 13px; flex: none; }
.steps li.active .s-num { background: #66c0f4; color: #1b2838; }

.panel { background: rgba(0,0,0,.28); border-radius: 4px; padding: 22px; }
.panel-title { color: #fff; font-size: 19px; font-weight: 500; margin: 0 0 18px; }
.sub-title { color: #fff; font-size: 15px; font-weight: 500; margin: 0 0 12px; }

.denom-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; }
.denom-item { background: rgba(255,255,255,.04); border: 2px solid transparent; border-radius: 8px; padding: 12px; cursor: pointer; text-align: center; transition: transform .15s, border-color .15s; font-family: var(--font); }
.denom-item:hover, .denom-item.selected { border-color: #67c1f5; background: rgba(103,193,245,.1); transform: translateY(-2px); }
.denom-btn { display: block; margin-top: 12px; padding: 8px 0; background: rgba(103,193,245,.18); color: #67c1f5; border-radius: 3px; font-size: 14px; }
.denom-item:hover .denom-btn { background: #67c1f5; color: #1b2838; }

.two-col { display: grid; grid-template-columns: minmax(0, 1fr) 320px; gap: 20px; align-items: start; }
.fld-label { display: block; font-size: 13px; color: #c6d4df; margin-bottom: 6px; }
.fld-row { display: flex; justify-content: space-between; align-items: baseline; margin-top: 18px; }
.fld-row .fld-label { margin-bottom: 6px; }
.counter { font-size: 12px; color: #798a95; }
.txt-input { width: 100%; height: 38px; background: rgba(0,0,0,.35); border: 1px solid #000; box-shadow: 1px 1px 0 rgba(91,132,181,.2); border-radius: 3px; color: #fff; font-size: 14px; padding: 0 10px; outline: none; font-family: var(--font); box-sizing: border-box; }
.txt-input:focus { border-color: #67c1f5; }

.picked-user { margin-top: 10px; display: flex; align-items: center; gap: 10px; background: rgba(103,193,245,.14); border: 1px solid rgba(103,193,245,.4); padding: 8px 12px; border-radius: 3px; }
.pu-txt { flex: 1; display: flex; flex-direction: column; }
.pu-txt strong { color: #fff; font-size: 14px; }
.pu-txt span { color: #8f98a0; font-size: 12px; }

.candidate-box { margin-top: 10px; background: rgba(0,0,0,.22); border-radius: 3px; padding: 8px; max-height: 236px; overflow-y: auto; }
.cand-head { font-size: 12px; color: #798a95; padding: 2px 6px 8px; }
.cand-empty { font-size: 13px; color: #8f98a0; padding: 12px 6px; }
.cand-row { width: 100%; display: flex; align-items: center; gap: 10px; padding: 7px 8px; background: transparent; border: 0; border-radius: 3px; cursor: pointer; color: #c6d4df; font-family: var(--font); text-align: left; }
.cand-row:hover, .cand-row.active { background: rgba(103,193,245,.16); color: #fff; }
.avatar { width: 26px; height: 26px; border-radius: 3px; background: #417a9b; color: #fff; display: inline-flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; flex: none; }
.c-name { font-size: 13px; font-weight: 500; max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.c-uname { font-size: 12px; color: #8f98a0; margin-left: auto; }

.msg-area { width: 100%; background: rgba(0,0,0,.35); border: 1px solid #000; border-radius: 3px; color: #fff; font-size: 14px; line-height: 20px; padding: 8px 10px; outline: none; resize: vertical; font-family: var(--font); box-sizing: border-box; }
.msg-area:focus { border-color: #67c1f5; }
.quick-msg { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 8px; }
.quick-msg button { background: rgba(255,255,255,.08); border: 1px solid rgba(255,255,255,.14); color: #b8bec4; border-radius: 14px; font-size: 12px; padding: 4px 10px; cursor: pointer; font-family: var(--font); }
.quick-msg button:hover { background: rgba(103,193,245,.2); color: #fff; }
.hint { font-size: 12px; color: #8f98a0; line-height: 18px; margin: 14px 0 0; }

.btn-row { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-top: 22px; }
.btn:disabled { opacity: .45; cursor: not-allowed; }
.big-btn > span { font-size: 14px; }
.link-btn { background: none; border: 0; color: #67c1f5; font-size: 13px; cursor: pointer; font-family: var(--font); }
.link-btn:hover { color: #fff; text-decoration: underline; }
.link-btn.danger { color: #ff8c8c; }

.preview-col { position: sticky; top: 60px; }
.preview-tip { font-size: 12px; color: #8f98a0; margin-top: 10px; line-height: 18px; }

.summary-lines { border: 1px solid rgba(255,255,255,.08); border-radius: 3px; }
.s-line { display: flex; justify-content: space-between; align-items: center; gap: 16px; padding: 11px 14px; border-bottom: 1px solid rgba(0,0,0,.35); color: #c6d4df; font-size: 13px; }
.s-line > span:first-child { color: #8f98a0; flex: none; }
.s-line strong { color: #fff; font-weight: 500; text-align: right; }
.s-line.total { border-bottom: 0; }
.total-val { font-size: 20px; color: #beee11 !important; }
.pay-select { background: #1b2838; color: #fff; border: 1px solid rgba(255,255,255,.25); border-radius: 3px; height: 32px; padding: 0 8px; font-size: 13px; outline: none; font-family: var(--font); }
.pay-select.small { height: 28px; font-size: 12px; }
.agree-line { display: flex; align-items: flex-start; gap: 8px; margin-top: 14px; font-size: 13px; color: #c6d4df; cursor: pointer; }
.agree-line input { margin-top: 3px; }
.agree-line a { color: #67c1f5; }

.done-box { background: rgba(0,0,0,.3); border-top: 3px solid #588a1b; border-radius: 3px; padding: 24px; }
.done-box h2 { color: #d2efa9; font-size: 24px; font-weight: 500; margin: 0 0 8px; }
.done-sub { color: #b8bec4; font-size: 14px; margin: 0 0 20px; }
.done-layout { display: grid; grid-template-columns: 340px minmax(0, 1fr); gap: 28px; align-items: start; }
.kv { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid rgba(255,255,255,.08); font-size: 13px; color: #c6d4df; }
.kv > span { color: #8f98a0; }
.done-actions { display: flex; gap: 10px; margin-top: 20px; flex-wrap: wrap; }
.mono { font-family: Consolas, monospace; letter-spacing: .5px; }

.faq { margin-top: 26px; }
.faq h2 { color: #fff; font-size: 19px; font-weight: 500; margin-bottom: 10px; }
.faq details { background: rgba(0,0,0,.22); margin-bottom: 6px; border-radius: 3px; padding: 0 14px; }
.faq summary { color: #67c1f5; font-size: 14px; padding: 12px 0; cursor: pointer; list-style: none; }
.faq summary::-webkit-details-marker { display: none; }
.faq summary::before { content: '▸ '; color: #8f98a0; }
.faq details[open] summary::before { content: '▾ '; }
.faq details p { color: #b8bec4; font-size: 13px; line-height: 20px; padding: 0 0 14px; margin: 0; }

.list-panel { margin-top: 16px; }
.list-desc { color: #b8bec4; font-size: 13px; line-height: 20px; margin-bottom: 14px; }
.empty { text-align: center; color: #8f98a0; padding: 60px 20px; background: rgba(0,0,0,.2); border-radius: 4px; }
.empty p { margin-bottom: 16px; color: #c6d4df; font-size: 15px; }

.card-list { display: flex; flex-direction: column; gap: 12px; }
.card-row { display: grid; grid-template-columns: 180px minmax(0, 1fr) auto; gap: 18px; align-items: center; background: rgba(0,0,0,.25); border-radius: 4px; padding: 14px 16px; }
.cr-title { color: #fff; font-size: 14px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.cr-msg { color: #c6d4df; font-size: 13px; margin: 7px 0 6px; line-height: 19px; word-break: break-word; }
.cr-meta { color: #8f98a0; font-size: 12px; line-height: 18px; }
.cr-actions { display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.unpaid-box { display: flex; align-items: center; gap: 6px; }
.st { display: inline-block; font-size: 11px; padding: 2px 7px; border-radius: 3px; }
.st-0 { background: rgba(255,184,77,.18); color: #ffb84d; }
.st-1 { background: rgba(26,159,255,.2); color: #67c1f5; }
.st-2 { background: rgba(92,139,29,.3); color: #d2efa9; }
.st-3 { background: rgba(255,255,255,.1); color: #8f98a0; }
.ok-txt { color: #a4d007; font-size: 13px; }
.muted-txt { color: #8f98a0; font-size: 13px; }

@media (max-width: 900px) {
  .banner-inner { flex-direction: column; align-items: stretch; padding: 18px 16px; }
  .denom-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
  .two-col { grid-template-columns: 1fr; }
  .preview-col { position: static; order: -1; }
  .done-layout { grid-template-columns: 1fr; }
  .card-row { grid-template-columns: 120px minmax(0, 1fr); gap: 12px; }
  .cr-actions { grid-column: 1 / -1; flex-direction: row; justify-content: flex-end; align-items: center; flex-wrap: wrap; }
  .steps { gap: 6px; }
  .steps li { padding: 10px 8px; font-size: 13px; gap: 6px; }
  .gc-tabs button { padding: 9px 12px; font-size: 13px; }
}
</style>
