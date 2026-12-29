// 业务联调回归脚本：使用临时测试账号完成 登录 → 加购 → 结算 → 支付 → 游戏库 → 防重复购买 全流程，结束后自动清理测试数据
import { execFileSync } from 'node:child_process'
import fs from 'node:fs'

const BASE = process.env.API_BASE || 'http://127.0.0.1:8080/api'
const MYSQL = fs.existsSync('C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe')
  ? 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
  : 'mysql'

function sql(q) {
  // 数据库密码通过环境变量 MYSQL_PWD 提供，避免真实密码硬编码进代码仓库
  const pwd = process.env.MYSQL_PWD
  if (!pwd) throw new Error('请先设置环境变量 MYSQL_PWD（本地数据库密码），例如: set MYSQL_PWD=<你的密码>')
  return execFileSync(MYSQL, ['-uroot', '-p' + pwd, '--default-character-set=utf8mb4', '-N', '-B', 'java2026', '-e', q], { encoding: 'utf8' }).trim()
}

async function call(method, path, { token, body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: token } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  })
  const j = await res.json()
  console.log(method.padEnd(6), path.padEnd(28), 'code=' + j.code, j.msg && j.code !== 200 ? j.msg : '')
  return j
}

const U = 'smoke_tmp_user'
function cleanup() {
  sql(`DELETE FROM order_item WHERE user_id IN (SELECT id FROM (SELECT id FROM user WHERE username='${U}') t);`)
  sql(`DELETE FROM \`order\` WHERE user_id IN (SELECT id FROM (SELECT id FROM user WHERE username='${U}') t);`)
  sql(`DELETE FROM cart WHERE user_id IN (SELECT id FROM (SELECT id FROM user WHERE username='${U}') t);`)
  sql(`DELETE FROM wishlist WHERE user_id IN (SELECT id FROM (SELECT id FROM user WHERE username='${U}') t);`)
  sql(`DELETE FROM user WHERE username='${U}';`)
  // 清理 zhangsan 上可能残留的测试购物车项
  sql("DELETE FROM cart WHERE user_id = 7 AND game_id IN (730, 2358720, 620);")
}

let ok = true
try {
  cleanup()
  sql(`INSERT INTO user (username, password, name, create_time) SELECT '${U}', password, '冒烟测试号', NOW() FROM user WHERE username='zhangsan';`)
  const login = await call('POST', '/user/doLogin', { body: { username: U, password: '123456' } })
  const token = login.data.tokenInfo.tokenValue

  // 挑选两款当前账号未拥有的游戏
  const page0 = await call('GET', '/game/page?pageNum=1&pageSize=30&sort=reviews', { token })
  const picks = page0.data.records.filter((g) => !g.owned).slice(0, 2)
  for (const g of picks) await call('POST', `/cart/${g.id}`, { token })
  const cart = await call('GET', '/cart', { token })
  console.log('   购物车:', cart.data.map((c) => `${c.game.name} ¥${c.game.price}`).join(' | '))

  const order = await call('POST', '/order/checkout', { token, body: {} })
  ok = ok && order.code === 200
  const pay = await call('POST', `/order/${order.data.id}/pay`, { token, body: { payMethod: 'alipay' } })
  ok = ok && pay.code === 200 && pay.data.status === 1
  const secondPay = await call('POST', `/order/${order.data.id}/pay`, { token, body: { payMethod: 'alipay' } })
  ok = ok && secondPay.code !== 200 // 重复支付拦截

  const lib = await call('GET', '/order/library', { token })
  console.log('   游戏库:', lib.data.map((x) => x.gameName).join(' | '))
  ok = ok && lib.data.length === picks.length

  const detail = await call('GET', `/game/${picks[0].id}`, { token })
  ok = ok && detail.data.owned === true

  // 重复购买已拥有游戏应被拦截
  await call('POST', `/cart/${picks[0].id}`, { token })
  const dup = await call('POST', '/order/checkout', { token })
  ok = ok && dup.code !== 200 && dup.msg.includes('已经拥有')
  console.log('   重复购买拦截提示:', dup.msg)

  const search = await call('GET', '/game/page?keyword=动作&pageSize=5&sort=price_asc')
  ok = ok && search.code === 200
  const filters = await call('GET', '/game/filters')
  ok = ok && filters.code === 200
  console.log(`\n业务冒烟测试结果: ${ok ? '全部通过' : '存在失败'}`)
} finally {
  cleanup()
}
process.exit(ok ? 0 : 1)
