/**
 * 工具函数：图片路径、价格、文案
 */

// 后端静态资源前缀（后端把 asset 目录映射为 /asset/**，Vite 代理 /api 到 8080）
export const ASSET_BASE = '/api/asset'

// 游戏图片：type 为文件名，如 header.jpg / capsule_231x87.jpg / library_hero.jpg / logo.png / screenshot_1.jpg
export const gameImg = (game, type = 'header.jpg') => `${ASSET_BASE}/${game.id}/${type}`

// Steam 国区价格格式：¥ 187.60
export function formatPrice(v) {
  const n = Number(v || 0)
  return `¥ ${n.toFixed(2)}`
}

// 带千分位的数字
export function formatCount(n) {
  return Number(n || 0).toLocaleString('en-US')
}

// 逗号分隔字符串 → 数组
export function splitCsv(s) {
  return s ? String(s).split(',').map((x) => x.trim()).filter(Boolean) : []
}

// 评测概括：特别好评 (2,053)
export function reviewText(game) {
  if (!game) return ''
  const total = game.reviewTotal || 0
  const desc = game.reviewDesc || (total > 0 ? '无用户评测' : '')
  return total > 0 ? `${desc} (${formatCount(total)})` : desc
}

// 好评率（百分比字符串）
export function positivePercent(game) {
  if (!game || !game.reviewTotal) return null
  return Math.round(((game.reviewPositive || 0) / game.reviewTotal) * 100)
}

// 平台数组
export const platformsOf = (game) => splitCsv(game?.platforms)
