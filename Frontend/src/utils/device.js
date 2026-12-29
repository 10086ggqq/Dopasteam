/**
 * 设备指纹采集：用于后端“同一台设备一个月内只能注册 1 个账号”的限制
 * - 指纹来源：Canvas 绘制特征 + WebGL 显卡型号 + 屏幕尺寸/色深 + CPU 核数/内存 + 时区/语言
 *   这些都是设备固有属性，清空缓存、换浏览器或换 IP 后计算结果依然一致
 * - 哈希：纯 JS 实现的 SHA-256。安卓手机用局域网 http://192.168.x.x 访问时不是安全上下文，
 *   浏览器没有 crypto.subtle，用纯 JS 实现才能保证任何环境都能算出 64 位十六进制指纹
 */

// 标准 SHA-256（输入 Uint8Array，输出 64 位小写十六进制）
function sha256Bytes(bytes) {
  const K = [
    0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
    0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
    0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
    0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
    0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
    0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
    0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
    0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
  ]
  const H = [0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19]
  const rotr = (x, n) => (x >>> n) | (x << (32 - n))

  const bitLen = bytes.length * 8
  // 补 0x80 后填充 0 直到长度 ≡ 56 (mod 64)，最后 8 字节放 bit 长度
  const paddedLen = ((bytes.length + 9 + 63) >> 6) << 6
  const msg = new Uint8Array(paddedLen)
  msg.set(bytes)
  msg[bytes.length] = 0x80
  const dv = new DataView(msg.buffer)
  dv.setUint32(paddedLen - 4, bitLen >>> 0, false)
  dv.setUint32(paddedLen - 8, Math.floor(bitLen / 4294967296), false)

  const w = new Int32Array(64)
  for (let i = 0; i < paddedLen; i += 64) {
    for (let t = 0; t < 16; t++) w[t] = dv.getInt32(i + t * 4, false)
    for (let t = 16; t < 64; t++) {
      const s0 = rotr(w[t - 15], 7) ^ rotr(w[t - 15], 18) ^ (w[t - 15] >>> 3)
      const s1 = rotr(w[t - 2], 17) ^ rotr(w[t - 2], 19) ^ (w[t - 2] >>> 10)
      w[t] = (w[t - 16] + s0 + w[t - 7] + s1) | 0
    }
    let [a, b, c, d, e, f, g, h] = H
    for (let t = 0; t < 64; t++) {
      const S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25)
      const ch = (e & f) ^ (~e & g)
      const t1 = (h + S1 + ch + K[t] + w[t]) | 0
      const S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22)
      const maj = (a & b) ^ (a & c) ^ (b & c)
      const t2 = (S0 + maj) | 0
      h = g; g = f; f = e; e = (d + t1) | 0
      d = c; c = b; b = a; a = (t1 + t2) | 0
    }
    H[0] = (H[0] + a) | 0; H[1] = (H[1] + b) | 0; H[2] = (H[2] + c) | 0; H[3] = (H[3] + d) | 0
    H[4] = (H[4] + e) | 0; H[5] = (H[5] + f) | 0; H[6] = (H[6] + g) | 0; H[7] = (H[7] + h) | 0
  }
  return H.map((n) => (n >>> 0).toString(16).padStart(8, '0')).join('')
}

function canvasSignal() {
  try {
    const c = document.createElement('canvas')
    c.width = 240
    c.height = 60
    const ctx = c.getContext('2d')
    if (!ctx) return 'no-2d'
    ctx.fillStyle = '#1b2838'
    ctx.fillRect(0, 0, 240, 60)
    const g = ctx.createLinearGradient(0, 0, 240, 0)
    g.addColorStop(0, '#1a9fff')
    g.addColorStop(1, '#a1cd44')
    ctx.fillStyle = g
    ctx.fillRect(12, 12, 216, 36)
    ctx.font = '16px Arial, "Microsoft YaHei", sans-serif'
    ctx.fillStyle = '#ffffff'
    ctx.fillText('DopaSteam设备#🎮', 18, 36)
    ctx.beginPath()
    ctx.arc(200, 30, 12, 0, Math.PI * 2)
    ctx.stroke()
    return c.toDataURL()
  } catch (e) {
    return 'canvas-err'
  }
}

function webglSignal() {
  try {
    const c = document.createElement('canvas')
    const gl = c.getContext('webgl') || c.getContext('experimental-webgl')
    if (!gl) return 'no-webgl'
    const ext = gl.getExtension('WEBGL_debug_renderer_info')
    if (ext) {
      return String(gl.getParameter(ext.UNMASKED_VENDOR_WEBGL)) + '|' + String(gl.getParameter(ext.UNMASKED_RENDERER_WEBGL))
    }
    return String(gl.getParameter(gl.VENDOR)) + '|' + String(gl.getParameter(gl.RENDERER))
  } catch (e) {
    return 'webgl-err'
  }
}

let cached = null

/**
 * 获取当前设备的稳定指纹（64 位小写十六进制）
 */
export function getDeviceFingerprint() {
  if (cached) return cached
  const parts = [
    canvasSignal(),
    webglSignal(),
    screen.width, screen.height, screen.colorDepth,
    navigator.hardwareConcurrency || '',
    navigator.deviceMemory || '',
    navigator.maxTouchPoints || 0,
    navigator.platform || '',
    navigator.language || '',
    (navigator.languages || []).join(','),
    (Intl.DateTimeFormat().resolvedOptions() || {}).timeZone || '',
  ]
  const bytes = new TextEncoder().encode(parts.join('##'))
  cached = sha256Bytes(bytes)
  return cached
}
