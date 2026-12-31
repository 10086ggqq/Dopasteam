// 轻量 Shell 静态检查：检查单行未闭合引号与 if/fi、do/done 结构配对
import fs from 'node:fs'
const file = process.argv[2]
const src = fs.readFileSync(file, 'utf8')
const lines = src.split('\n')
const stack = []
const errors = []

lines.forEach((raw, i) => {
  let inS = false, inD = false
  let out = ''
  for (let j = 0; j < raw.length; j++) {
    const c = raw[j]
    if (c === '\\' && !inS) { j++; continue }
    if (c === "'" && !inD) { inS = !inS; continue }
    if (c === '"' && !inS) { inD = !inD; continue }
    if (c === '#' && !inS && !inD) break
    out += c
  }
  if (inS) errors.push(`line ${i + 1} 单引号未闭合: ${raw}`)
  if (inD) errors.push(`line ${i + 1} 双引号未闭合: ${raw}`)
  const clean = out.replace(/\$\(\([^)]*\)\)/g, ' ').replace(/\$\([^)]*\)/g, ' ').replace(/[();{}]/g, ' ')
  const toks = clean.trim().split(/[\s&|]+/).filter(Boolean)
  for (const t of toks) {
    if (t === 'if') stack.push('fi@' + (i + 1))
    else if (t === 'fi') {
      const top = stack.pop()
      if (!top || !top.startsWith('fi@')) errors.push(`第 ${i + 1} 行 fi 不匹配`)
    } else if (t === 'for' || t === 'while' || t === 'until') {
      stack.push('do@' + (i + 1))
    } else if (t === 'done') {
      const idx = stack.map((x) => x.startsWith('do@')).lastIndexOf(true)
      if (idx < 0) errors.push(`第 ${i + 1} 行 done 不匹配`)
      else stack.splice(idx, 1)
    } else if (t === 'case') stack.push('esac@' + (i + 1))
    else if (t === 'esac') {
      const top = stack.pop()
      if (!top || !top.startsWith('esac@')) errors.push(`第 ${i + 1} 行 esac 不匹配`)
    }
  }
})

console.log('CRLF 数量:', (src.match(/\r\n/g) || []).length)
console.log('未闭合块栈:', stack)
console.log('错误列表:', errors.length ? errors : '无')
process.exit(errors.length || stack.length ? 1 : 0)
