/**
 * 注册限制联调测试脚本
 * 覆盖：
 *  1. 无设备指纹 / 非法指纹直接调接口被拒
 *  2. 正常注册第 1 个账号成功，记录 IP 与设备指纹、种下 dopa_did Cookie
 *  3. 同 IP 再注册被拒（换指纹、伪造 X-Forwarded-For、并发批量请求均无效）
 *  4. 同设备（不同 IP）再注册被拒；保留 Cookie 篡改指纹也被拒
 *  5. 满一个月后（模拟 35 天前注册的记录）同 IP 同设备可重新注册
 *  6. 用户总数达到 200 后：注册接口、原 CRUD 接口、直接 SQL INSERT 均被拒绝（200 人后禁止新注册）
 * 测试结束会自动清理所有测试数据，恢复 user 表到测试前的状态。
 */
import { execFileSync } from 'node:child_process'
import fs from 'node:fs'
import net from 'node:net'
import crypto from 'node:crypto'

// 清理本机 IP 的“每分钟最多 5 次注册尝试”短窗口限流计数（本脚本测试的是月度/IP/设备规则）
function clearRegRate() {
  return new Promise((resolve) => {
    const s = net.createConnection(6379, '127.0.0.1')
    const k = 'sec:reg:rate:127.0.0.1'
    const cmd = `*2\r\n$6\r\nSELECT\r\n$1\r\n1\r\n*2\r\n$3\r\nDEL\r\n$${Buffer.byteLength(k)}\r\n${k}\r\n`
    const t = setTimeout(() => { s.destroy(); resolve() }, 1500)
    s.on('connect', () => s.write(cmd))
    s.on('data', () => { clearTimeout(t); s.destroy(); resolve() })
    s.on('error', () => { clearTimeout(t); resolve() })
    s.on('close', () => { clearTimeout(t); resolve() })
  })
}

const API = process.env.API_BASE || 'http://127.0.0.1:8080/api'
const MYSQL = fs.existsSync('C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe')
  ? 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
  : 'mysql'

function sql(query) {
  // 数据库密码通过环境变量 MYSQL_PWD 提供，避免真实密码硬编码进代码仓库
  const pwd = process.env.MYSQL_PWD
  if (!pwd) throw new Error('请先设置环境变量 MYSQL_PWD（本地数据库密码），例如: set MYSQL_PWD=<你的密码>')
  return execFileSync(MYSQL, ['-uroot', '-p' + pwd, '--default-character-set=utf8mb4', '-N', '-B', 'java2026', '-e', query], {
    encoding: 'utf8',
    stdio: ['ignore', 'pipe', 'pipe'],
  }).trim()
}

async function register(body, headers = {}) {
  await clearRegRate()
  const res = await fetch(`${API}/user/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...headers },
    body: JSON.stringify(body),
  })
  const setCookie = res.headers.get('set-cookie') || ''
  const json = await res.json()
  return { ...json, setCookie }
}

const hex64 = (s) => crypto.createHash('sha256').update(s).digest('hex')
const DEV_A = hex64('device-A')
const DEV_B = hex64('device-B')
const DEV_C = hex64('device-C')
const DEV_D = hex64('device-D')
const PWD = '123456'

let passed = 0
let failed = 0
function check(name, cond, detail) {
  if (cond) { passed++; console.log(`  [PASS] ${name}`) }
  else { failed++; console.log(`  [FAIL] ${name} -> ${JSON.stringify(detail)}`) }
}

const initialCount = Number(sql('SELECT COUNT(*) FROM user;'))
console.log(`初始用户数: ${initialCount}`)

try {
  console.log('\n--- 1. 防脚本：设备指纹格式校验 ---')
  const noDev = await register({ username: 'script1', password: PWD })
  check('不带 deviceId 拒绝注册', noDev.code !== 200, noDev)
  const badDev = await register({ username: 'script1', password: PWD, deviceId: 'abc123' })
  check('非法 deviceId 拒绝注册', badDev.code !== 200, badDev)

  console.log('\n--- 2. 首次正常注册 ---')
  const r1 = await register({ username: 'testreg_a', password: PWD, name: '测试A', deviceId: DEV_A })
  check('第一个账号注册成功', r1.code === 200, r1)
  check('种下了 dopa_did HttpOnly Cookie', r1.setCookie.includes(`dopa_did=${DEV_A}`) && r1.setCookie.toLowerCase().includes('httponly'), r1.setCookie)
  const dbRow = sql("SELECT CONCAT(register_ip, '|', register_device) FROM user WHERE username='testreg_a';")
  check('数据库正确落库 register_ip 与 register_device', dbRow === `127.0.0.1|${DEV_A}`, dbRow)
  check('返回的用户 JSON 不泄露 IP/设备指纹字段', !('registerIp' in (r1.data || {})) && !('password' in (r1.data || {})), r1.data)

  console.log('\n--- 3. 同一 IP 一个月内只能注册 1 个（防脚本绕过） ---')
  const r2 = await register({ username: 'testreg_ip', password: PWD, deviceId: DEV_B })
  check('换指纹但同 IP 被拒', r2.code !== 200 && r2.msg.includes('IP'), r2)
  const r3 = await register({ username: 'testreg_xff', password: PWD, deviceId: DEV_C }, { 'X-Forwarded-For': '203.0.113.88', 'X-Real-IP': '203.0.113.88' })
  check('伪造 X-Forwarded-For 无效，仍被 IP 限制拦截', r3.code !== 200 && r3.msg.includes('IP'), r3)
  const burst = await Promise.all(
    Array.from({ length: 8 }, (_, i) => (async () => {
      await clearRegRate()
      return register({ username: `testreg_b${i}`, password: PWD, deviceId: hex64('burst-' + i) })
    })())
  )
  await clearRegRate()
  check('并发 8 个批量请求全部被拦截', burst.every((r) => r.code !== 200), burst.map((r) => r.code))

  console.log('\n--- 4. 同一台设备一个月内只能注册 1 个（与 IP 独立） ---')
  // 把 testreg_a 的 IP 改成别的地址，单独测设备限制
  sql("UPDATE user SET register_ip='203.0.113.10' WHERE username='testreg_a';")
  const r4 = await register({ username: 'testreg_dev', password: PWD, deviceId: DEV_A })
  check('相同设备指纹 + 不同 IP 仍被拒（触发设备限制）', r4.code !== 200 && r4.msg.includes('设备'), r4)
  const r5 = await register({ username: 'testreg_ck', password: PWD, deviceId: DEV_B }, { Cookie: `dopa_did=${DEV_A}` })
  check('篡改提交指纹但保留设备 Cookie 仍被拒', r5.code !== 200 && r5.msg.includes('设备'), r5)

  console.log('\n--- 5. 满一个月后自动解除限制 ---')
  // 模拟上次注册是在 35 天前（超过一个月）
  sql(`UPDATE user SET create_time = DATE_SUB(NOW(), INTERVAL 35 DAY), register_ip = '127.0.0.1', register_device = '${DEV_A}' WHERE username = 'testreg_a';`)
  const r6 = await register({ username: 'testreg_next', password: PWD, deviceId: DEV_A })
  check('35 天前的注册记录不再占用名额，可正常注册新号', r6.code === 200, r6)
  // 清理本轮测试注册的所有账号
  sql("DELETE FROM user WHERE username LIKE 'testreg\\_%';")

  console.log('\n--- 6. 用户总数最多 200 个 ---')
  const curCount = Number(sql('SELECT COUNT(*) FROM user;'))
  const need = 200 - curCount
  if (need > 0) {
    // 构造 192 条占位记录凑满 200（绕过 insert 触发器限制？不会，插入后总数恰好 200，触发器允许）
    const values = []
    for (let i = 0; i < need; i++) {
      values.push(`('tmp_full_${i}', NULL, 'tmp${i}', NOW(), NULL, NULL)`)
    }
    sql(`INSERT INTO user (username, password, name, create_time, register_ip, register_device) VALUES ${values.join(',')};`)
  }
  const c200 = Number(sql('SELECT COUNT(*) FROM user;'))
  check('数据库当前用户数恰好为 200', c200 === 200, c200)

  const regFull = await register({ username: 'testreg_full', password: PWD, deviceId: DEV_D })
  check('满 200 后注册接口拒绝并返回友好中文提示', regFull.code !== 200 && regFull.msg.includes('200'), regFull)

  // 登录测试账号拿 token，验证后台 CRUD 接口也插不进去
  const loginRes = await fetch(`${API}/user/doLogin`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: 'zhangsan', password: PWD }) }).then((r) => r.json())
  const token = loginRes.data?.tokenInfo?.tokenValue
  const crudRes = await fetch(`${API}/user`, { method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: token }, body: JSON.stringify({ name: 'crud_extra', username: 'crud_extra' }) })
  const crudJson = await crudRes.json()
  check('满 200 后原 CRUD 新增接口同样被拦截', crudJson.code !== 200, crudJson)

  // 直接执行 SQL 插入第 201 个，验证数据库触发器兜底
  let triggerBlocked = false
  try {
    sql("INSERT INTO user (name, username, create_time) VALUES ('direct_sql', 'direct_sql', NOW());")
  } catch (e) {
    triggerBlocked = String(e.stderr || e.message).includes('User limit reached')
  }
  check('绕过接口直接 SQL INSERT 被数据库触发器拒绝', triggerBlocked)
  check('触发器拦截后用户数仍为 200（未多插）', Number(sql('SELECT COUNT(*) FROM user;')) === 200)
} finally {
  // 无论测试是否中断，都清理所有测试数据，恢复初始状态
  sql("DELETE FROM user WHERE username LIKE 'testreg\\_%' OR username LIKE 'tmp\\_full\\_%' OR username LIKE 'crud\\_extra' OR username = 'direct_sql';")
  await clearRegRate()
}

const finalCount = Number(sql('SELECT COUNT(*) FROM user;'))
const leftoverIp = Number(sql('SELECT COUNT(*) FROM user WHERE register_ip IS NOT NULL;'))
console.log(`\n清理后用户数: ${finalCount}（初始 ${initialCount}），残留 register_ip 占用记录: ${leftoverIp}`)
console.log(`\n测试结果: ${passed} 通过, ${failed} 失败`)
process.exit(failed > 0 || finalCount !== initialCount ? 1 : 0)
