/**
 * 安全测试脚本（修复后验证版，只针对本地运行的后端 http://127.0.0.1:8080）
 * 测试项全部 PASS 才算通过；结束后自动清理测试账号、测试订单和 Redis 限流计数，不影响本地正常使用。
 */
import crypto from 'node:crypto'
import http from 'node:http'
import net from 'node:net'
import fs from 'node:fs'
import { execFileSync } from 'node:child_process'

const BASE = process.env.SEC_BASE || 'http://127.0.0.1:8080'
const OUT = process.argv[2] || 'security-after.json'
const MYSQL = fs.existsSync('C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe')
  ? 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
  : 'mysql'

function sql(q) {
  // 数据库密码通过环境变量 MYSQL_PWD 提供，避免真实密码硬编码进代码仓库
  const pwd = process.env.MYSQL_PWD
  if (!pwd) throw new Error('请先设置环境变量 MYSQL_PWD（本地数据库密码），例如: set MYSQL_PWD=<你的密码>')
  return execFileSync(MYSQL, ['-uroot', '-p' + pwd, '--default-character-set=utf8mb4', '-N', '-B', 'java2026', '-e', q], { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim()
}

// 极简 Redis RESP 客户端（用于测试后清理限流计数 key）
function redisCmd(...args) {
  return new Promise((resolve, reject) => {
    const s = net.createConnection(6379, '127.0.0.1')
    let buf = ''
    const done = (val) => { s.destroy(); resolve(val) }
    const timer = setTimeout(() => done('TIMEOUT'), 2000)
    s.on('connect', () => {
      const sendCmd = (arr) => `*${arr.length}\r\n` + arr.map((a) => `$${Buffer.byteLength(a)}\r\n${a}\r\n`).join('')
      s.write(sendCmd(['SELECT', '1']) + sendCmd(args))
    })
    s.on('data', (d) => { buf += d.toString('utf8') })
    s.on('close', () => { clearTimeout(timer); resolve(buf) })
    s.on('error', (e) => { clearTimeout(timer); resolve('ERR ' + e.message) })
  })
}
async function clearRateKeys() {
  const keys = ['sec:login:ip:127.0.0.1', 'sec:reg:rate:127.0.0.1', 'sec:login:user:sec_brute_target', 'sec:login:user:nonexistent_brute_user']
  for (const k of keys) {
    // 先发送 DEL（SELECT 1 已由 redisCmd 前置执行，这里独立发命令避免解析歧义）
    await new Promise((resolve) => {
      const s = net.createConnection(6379, '127.0.0.1')
      const cmd = `*2\r\n$6\r\nSELECT\r\n$1\r\n1\r\n*2\r\n$3\r\nDEL\r\n$${Buffer.byteLength(k)}\r\n${k}\r\n`
      const t = setTimeout(() => { s.destroy(); resolve() }, 1500)
      s.on('connect', () => s.write(cmd))
      s.on('data', () => { clearTimeout(t); s.destroy(); resolve() })
      s.on('error', () => { clearTimeout(t); resolve() })
      s.on('close', () => { clearTimeout(t); resolve() })
    })
  }
}

function rawHttp(method, path, bodyObj, headers = {}) {
  return new Promise((resolve, reject) => {
    const u = new URL(BASE)
    const body = bodyObj !== undefined && bodyObj !== null ? (typeof bodyObj === 'string' ? bodyObj : JSON.stringify(bodyObj)) : null
    const req = http.request({
      hostname: u.hostname, port: u.port, method, path,
      headers: {
        ...(body !== null ? { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body) } : {}),
        ...headers,
      },
      timeout: 8000,
    }, (res) => {
      let data = ''
      res.on('data', (c) => { data += c })
      res.on('end', () => {
        let json = null
        try { json = JSON.parse(data) } catch (e) { /* 非 JSON */ }
        resolve({ status: res.statusCode, headers: res.headers, text: data, json })
      })
    })
    req.on('error', reject)
    req.on('timeout', () => { req.destroy(new Error('timeout')) })
    if (body !== null) req.write(body)
    req.end()
  })
}

const results = []
function record(id, category, title, safe, evidence = '') {
  results.push({ id, category, title, status: safe ? 'PASS' : 'FAIL', evidence })
  console.log(`${safe ? '[PASS]' : '[FAIL]'} ${id} ${title}${!safe ? ' -> ' + JSON.stringify(evidence).slice(0, 220) : ''}`)
}

const TEST_USERNAMES = [
  'sec_test_u1', 'sec_test_u2', 'sec_brute_target', 'sec_victim', 'sec_crud_bypass', 'seclongpwd', 'sec_sqli',
  'sec_norm_1', 'sec_norm_x1', "sec' OR '1'='1",
]
function cleanupAllTestData() {
  const list = TEST_USERNAMES.map((u) => `'${u.replace(/'/g, "''")}'`).join(',')
  // 按明确创建的测试账号名删除（含 sec' OR '1'='1 精确字面值）
  sql(`DELETE FROM user WHERE username IN (${list}) OR username IN ('sec_test_u1','sec_test_u2');`)
}

try {
  await clearRateKeys()
  cleanupAllTestData()
  const initialUsers = Number(sql('SELECT COUNT(*) FROM user;'))
  const zsPwdHash = sql("SELECT password FROM user WHERE username='zhangsan';")

  // ================= 一、SQL 注入专项 =================
  const loginSqliPayloads = [
    "' OR '1'='1", "' OR 1=1-- ", "admin'--", "' OR 1=1#", "' OR 'x'='x",
    "' UNION SELECT 1,2,3,4,5,6,7-- ", "' AND SLEEP(2)-- ", "'/**/OR/**/1=1--",
    "'); DROP TABLE user;--", "1' OR 1=1 LIMIT 1--",
  ]
  let loginSqliBypass = false
  for (const p of loginSqliPayloads) {
    await clearRateKeys()
    const t0 = Date.now()
    const r = await rawHttp('POST', '/api/user/doLogin', { username: p, password: p })
    const dt = Date.now() - t0
    if (r.json?.code === 200 && r.json?.data?.tokenInfo) loginSqliBypass = true
    if (p.includes('SLEEP') && dt > 1800) loginSqliBypass = true
    if (r.text.includes('SQLSyntax') || r.text.includes('syntax')) loginSqliBypass = true
  }
  record('SQLI-LOGIN', 'SQL 注入', '登录框 SQL 注入（万能密码/注释/联合查询/盲注/堆叠）', !loginSqliBypass)

  // 注册注入：即便输入被当作普通字符串存储（参数绑定），也必须严格等值落库、无语法报错、不改表结构
  const regPayloads = [
    { username: "sec' OR '1'='1", password: 'Passw0rd9' },
    { username: 'sec_sqli', password: "123456'); DROP TABLE user;--" },
    { username: "sec_sqli') VALUES ('x", password: '123456' },
    { username: "sec_sqli\\", password: '123456' },
  ]
  let regSqliOk = true
  const regEvidence = []
  for (const b of regPayloads) {
    await clearRateKeys()
    const r = await rawHttp('POST', '/api/user/register', { ...b, deviceId: crypto.randomBytes(32).toString('hex') })
    regEvidence.push({ u: b.username, code: r.json?.code, msg: r.json?.msg })
    if (r.text.includes('SQLSyntax') || r.text.includes('syntax')) regSqliOk = false
    if (r.json?.code === 200) {
      // 若注册成功，数据库里的 username 必须与输入字符串完全相等（参数绑定字面值），不得被截断或拼入 SQL
      const exact = Number(sql(`SELECT COUNT(*) FROM user WHERE username='${b.username.replace(/'/g, "''")}';`))
      if (exact !== 1) regSqliOk = false
    }
  }
  sql('SELECT COUNT(*) FROM user;')
  record('SQLI-REG', 'SQL 注入', '注册框 SQL 注入（引号闭合/堆叠删表/反斜杠转义）', regSqliOk, regEvidence)

  const gameCountBefore = Number(sql('SELECT COUNT(*) FROM game;'))
  const g1 = await rawHttp('GET', `/api/game/page?keyword=${encodeURIComponent("' OR '1'='1")}&sort=${encodeURIComponent("price_asc; DROP TABLE game--")}`)
  const g2 = await rawHttp('GET', `/api/game/page?genre=${encodeURIComponent("') OR 1=1--")}&tag=${encodeURIComponent("' OR 'a'='a")}&sort=${encodeURIComponent("(select sleep(1))")}`)
  const g3 = await rawHttp('GET', `/api/game/page?pageNum=${encodeURIComponent("1 OR 1=1")}&pageSize=${encodeURIComponent("20; DROP TABLE user--")}`)
  const gameCountAfter = Number(sql('SELECT COUNT(*) FROM game;'))
  const searchTotal = Number(g1.json?.data?.total ?? 0)
  record('SQLI-GAME', 'SQL 注入', '搜索 keyword / sort / genre / tag / 分页参数 SQL 注入', gameCountAfter === gameCountBefore && searchTotal === 0 && g3.json?.code === 400, { total1: searchTotal, code3: g3.json?.code })

  // ================= 二、登录 / 注册安全 =================
  // 超长密码限制（>64 位应直接拒绝并提示密码长度）
  const longPwd = await rawHttp('POST', '/api/user/register', { username: 'seclongpwd', password: 'a'.repeat(5000), deviceId: crypto.randomBytes(32).toString('hex') })
  record('PWD-MAX-LEN', '参数校验', '注册超长密码（5000 字符）被明确拦截', longPwd.json?.code === 400 && String(longPwd.json?.msg).includes('密码长度'), longPwd.json?.msg)

  // 危险字符用户名与 XSS 昵称拒绝
  const xssReg = await rawHttp('POST', '/api/user/register', { username: '<script>alert(1)</script>', password: '123456', name: '<img src=x onerror=alert(1)>', deviceId: crypto.randomBytes(32).toString('hex') })
  await clearRateKeys()
  const longName = await rawHttp('POST', '/api/user/register', { username: 'sec_norm_x1', password: 'abc123456', name: 'a'.repeat(40), deviceId: crypto.randomBytes(32).toString('hex') })
  await clearRateKeys()
  record('XSS-INPUT', 'XSS 防护', '用户名/昵称含脚本标签、超长昵称被服务端拒绝', xssReg.json?.code === 400 && longName.json?.code === 400, { xss: xssReg.json?.msg, longName: longName.json?.msg })

  // 准备普通测试账号 u1 / u2 / brute
  for (const [u, n] of [['sec_test_u1', '安全测试U1'], ['sec_test_u2', '安全测试U2'], ['sec_brute_target', '爆破测试号']]) {
    sql(`INSERT INTO user (username, password, name, email, create_time) SELECT '${u}', password, '${n}', '${u}@test.local', NOW() FROM user WHERE username='zhangsan';`)
  }
  const u1 = sql("SELECT id FROM user WHERE username='sec_test_u1';")
  const u2 = sql("SELECT id FROM user WHERE username='sec_test_u2';")

  // 登录暴力破解：账号维度连续失败 5 次后锁定，即使第 6 次输对密码也被拒绝
  await clearRateKeys()
  let userLockedAt = -1
  for (let i = 1; i <= 6; i++) {
    const r = await rawHttp('POST', '/api/user/doLogin', { username: 'sec_brute_target', password: 'wrong_pwd_' + i })
    if (String(r.json?.msg || '').includes('锁定') || String(r.json?.msg || '').includes('频繁')) { userLockedAt = i; break }
  }
  const rightPwdWhileLocked = await rawHttp('POST', '/api/user/doLogin', { username: 'sec_brute_target', password: '123456' })
  record('BRUTE-USER-LOCK', '防暴力破解', '同一账号连续失败触发临时锁定（锁定期内正确密码也不放行）', userLockedAt > 0 && userLockedAt <= 6 && rightPwdWhileLocked.json?.code !== 200, { userLockedAt, msg: rightPwdWhileLocked.json?.msg })

  // 账号枚举检查：不存在账号与错误密码返回提示一致（先在未限流状态下测）
  await clearRateKeys()
  sql("UPDATE user SET password=password WHERE username='sec_brute_target';")
  const enumA = await rawHttp('POST', '/api/user/doLogin', { username: 'no_such_user_999888', password: 'x123456' })
  const enumB = await rawHttp('POST', '/api/user/doLogin', { username: 'sec_test_u2', password: 'x123456' })
  await clearRateKeys()
  record('ENUM-LOGIN', '信息泄露', '登录失败提示一致，不可枚举账号是否存在', enumA.json?.msg === enumB.json?.msg, { a: enumA.json?.msg, b: enumB.json?.msg })

  // IP 维度限流（不同账号失败累计达到阈值后触发）
  await clearRateKeys()
  let ipBlocked = false
  for (let i = 1; i <= 22; i++) {
    const r = await rawHttp('POST', '/api/user/doLogin', { username: 'unknown_' + i, password: 'wrong' })
    if (String(r.json?.msg || '').includes('频繁')) { ipBlocked = true; break }
  }
  record('BRUTE-IP-LIMIT', '防暴力破解', '同一 IP 高频失败尝试触发限流（防密码喷洒）', ipBlocked)
  await clearRateKeys()

  // 正常登录拿 token
  const login1 = await rawHttp('POST', '/api/user/doLogin', { username: 'sec_test_u1', password: '123456' })
  const token1 = login1.json?.data?.tokenInfo?.tokenValue
  record('AUTH-LOGIN-OK', '基础功能', '正常账号密码可正常登录', !!token1, login1.json)

  // 登录响应 Set-Cookie 不包含 token（Cookie 不承载登录态）
  const setCookieHeader = String(login1.headers['set-cookie'] || '')
  record('SESSION-NO-COOKIE', '会话安全', '登录响应不再下发包含 token 的 Cookie', !setCookieHeader.includes('Authorization='), setCookieHeader)

  // 只带 Cookie 不带 Header 调用受保护接口 → 必须 401
  const cookieAuth = await rawHttp('GET', '/api/cart', null, { Cookie: `Authorization=${token1}` })
  record('CSRF-COOKIE-AUTH', '会话安全', '服务端拒绝仅通过 Cookie 携带 token 的鉴权（消除 CSRF）', cookieAuth.json?.code === 401, { code: cookieAuth.json?.code })

  const authH = { Authorization: token1 }

  // ================= 三、越权与权限测试 =================
  const crudResults = {
    postUser: (await rawHttp('POST', '/api/user', { username: 'sec_crud_bypass', name: '绕过', password: '123456' }, authH)).json?.code,
    putUser: (await rawHttp('PUT', '/api/user', { id: 1, name: 'HACKED', email: 'hacker@evil.com' }, authH)).json?.code,
    delUser: (await rawHttp('DELETE', `/api/user/${u2}`, null, authH)).json?.code,
    listUser: (await rawHttp('GET', '/api/user', null, authH)).json?.code,
    pageUser: (await rawHttp('GET', '/api/user/page', null, authH)).json?.code,
    getOther: (await rawHttp('GET', `/api/user/${u2}`, null, authH)).json?.code,
    getSelf: (await rawHttp('GET', `/api/user/${u1}`, null, authH)).json?.code,
  }
  const name1Unchanged = sql('SELECT name FROM user WHERE id=1;') === 'Jone'
  const u2StillExists = Number(sql(`SELECT COUNT(*) FROM user WHERE id=${u2};`)) === 1
  const crudBypassNotCreated = Number(sql("SELECT COUNT(*) FROM user WHERE username='sec_crud_bypass';")) === 0
  record('IDOR-CRUD-BLOCKED', '越权访问', '普通用户调用后台 CRUD（增/改/删/列表/分页）全部被拒', [crudResults.postUser, crudResults.putUser, crudResults.delUser, crudResults.listUser, crudResults.pageUser].every((c) => c === 403) && name1Unchanged && u2StillExists && crudBypassNotCreated, crudResults)
  record('IDOR-USER-GET', '越权访问', '普通用户不能读取他人 /user/{id}，但可读取本人', crudResults.getOther === 403 && crudResults.getSelf === 200, crudResults)

  const noAuth = await rawHttp('GET', '/api/cart')
  record('AUTH-REQUIRED', '认证鉴权', '未登录访问受保护接口返回 401', noAuth.json?.code === 401)

  // 订单越权与支付白名单
  const otherOrder = await rawHttp('GET', '/api/order/1', null, authH)
  record('IDOR-ORDER', '越权访问', '访问他人订单详情被拒绝', otherOrder.json?.code !== 200)

  // 取一个未拥有的游戏加购下单（测试后完整清理订单与库存）
  const gamesPage = await rawHttp('GET', '/api/game/page?pageNum=1&pageSize=30')
  const cartBefore = await rawHttp('GET', '/api/cart', null, authH)
  const cartIds = new Set((cartBefore.json?.data || []).map((c) => c.game?.id))
  const candidate = (gamesPage.json?.data?.records || []).find((g) => !cartIds.has(g.id))
  let payTestOk = false
  let payEvidence = null
  if (candidate) {
    await rawHttp('POST', `/api/cart/${candidate.id}`, null, authH)
    const co = await rawHttp('POST', '/api/order/checkout', { gameIds: [candidate.id] }, authH)
    const oid = co.json?.data?.id
    if (oid) {
      const badMethod = await rawHttp('POST', `/api/order/${oid}/pay`, { payMethod: 'hack_method' }, authH)
      const goodPay = await rawHttp('POST', `/api/order/${oid}/pay`, { payMethod: 'wechat' }, authH)
      const secondPay = await rawHttp('POST', `/api/order/${oid}/pay`, { payMethod: 'wechat' }, authH)
      payTestOk = badMethod.json?.code !== 200 && goodPay.json?.code === 200 && secondPay.json?.code !== 200
      payEvidence = { badMethod: badMethod.json?.msg, goodPay: goodPay.json?.code, secondPay: secondPay.json?.msg }
      sql(`DELETE FROM order_item WHERE order_id=${Number(oid)};`)
      sql(`DELETE FROM \`order\` WHERE id=${Number(oid)};`)
    }
  }
  record('PAY-VALIDATION', '业务安全', '支付接口校验支付方式白名单且防止重复支付', payTestOk, payEvidence)

  // ================= 四、参数边界 / 异常 / 资源耗尽 / 路径遍历 / CORS / 响应头 =================
  const typeErr = await rawHttp('GET', '/api/game/not_a_number_abc')
  const typeLeak = /Failed to convert|java\.lang\.|MethodArgumentType/.test(typeErr.text)
  record('ERR-TYPE-LEAK', '信息泄露', '非法 ID 类型不泄露内部类名/异常详情', typeErr.json?.code === 400 && !typeLeak, typeErr.json?.msg)

  const badJson = await rawHttp('POST', '/api/user/doLogin', '{"username": {"a":1}}')
  const jsonLeak = /Cannot deserialize|jackson|tools\./i.test(badJson.text)
  record('ERR-JSON-LEAK', '信息泄露', '畸形 JSON 不泄露 Jackson 反序列化内部信息', badJson.json?.code === 400 && !jsonLeak, badJson.json?.msg)

  const bigPage = await rawHttp('GET', '/api/game/page?pageNum=-5&pageSize=100000')
  record('DOS-PAGE-SIZE', '资源耗尽', '分页参数限制 pageSize<=100 且页码>=1', bigPage.json?.code === 200 && bigPage.json?.data?.size <= 100 && Number(bigPage.json?.data?.current) >= 1, { size: bigPage.json?.data?.size, current: bigPage.json?.data?.current })

  const trav1 = await rawHttp('GET', '/api/asset/..%2f..%2f..%2fapplication.yml')
  const trav2 = await rawHttp('GET', '/api/asset/%2e%2e/%2e%2e/pom.xml')
  record('PATH-TRAVERSAL', '目录遍历', '静态资源路径遍历防护', trav1.status !== 200 && trav2.status !== 200, `HTTP ${trav1.status}, ${trav2.status}`)

  const evilCors = await rawHttp('GET', '/api/game/home', null, { Origin: 'https://attacker.example.com' })
  const goodCors = await rawHttp('GET', '/api/game/home', null, { Origin: 'http://localhost:5173' })
  record('CORS-WHITELIST', '跨域安全', 'CORS 拒绝非白名单来源、允许本地白名单来源', evilCors.headers['access-control-allow-origin'] !== '*' && !evilCors.headers['access-control-allow-origin'] && goodCors.headers['access-control-allow-origin'] === 'http://localhost:5173', { evil: evilCors.headers['access-control-allow-origin'], good: goodCors.headers['access-control-allow-origin'] })

  record('SEC-HEADERS', '安全响应头', '安全响应头齐全且不暴露 Sa-Token 指纹', evilCors.headers['x-frame-options'] === 'SAMEORIGIN' && evilCors.headers['x-content-type-options'] === 'nosniff' && !!evilCors.headers['referrer-policy'] && evilCors.headers['server'] !== 'sa-server', { server: evilCors.headers['server'], ref: evilCors.headers['referrer-policy'] })

  const meRes = await rawHttp('GET', '/api/user/me', null, authH)
  record('SENSITIVE-FIELD', '敏感信息', '用户接口不返回密码哈希、注册 IP、设备指纹', !/"password"\s*:|"registerIp"\s*:|"registerDevice"\s*:/.test(meRes.text))

  // 确保 zhangsan 密码未被测试改变
  sql(`UPDATE user SET password='${zsPwdHash}' WHERE username='zhangsan';`)
  console.log(`\n初始用户数: ${initialUsers}`)
} finally {
  cleanupAllTestData()
  await clearRateKeys()
  const finalUsers = Number(sql('SELECT COUNT(*) FROM user;'))
  fs.writeFileSync(OUT, JSON.stringify({ time: new Date().toISOString(), results }, null, 2), 'utf8')
  const pass = results.filter((r) => r.status === 'PASS').length
  const fail = results.filter((r) => r.status === 'FAIL').length
  console.log(`\n测试汇总: ${pass} 通过, ${fail} 失败；清理后用户数: ${finalUsers}；结果文件: ${OUT}`)
  process.exit(fail > 0 ? 1 : 0)
}
