/**
 * 从 Steam 公开的商店接口 / CDN 抓取真实游戏图片与元数据
 *
 * 用法（在项目根目录执行）：
 *   node tools/fetch-steam-assets.mjs
 *
 * 产出：
 *   1. asset/<appid>/ 下的游戏图片（header / capsule / library_hero / logo / 截图）
 *   2. src/main/resources/sql/data.sql —— game 表的 INSERT 语句（主键直接使用 Steam appid）
 *
 * 说明：仅供本地学习项目使用，图片版权归 Valve 及各发行商所有，请勿商用或公开部署。
 */
import fs from 'node:fs';
import path from 'node:path';
import { execFile } from 'node:child_process';
import { promisify } from 'node:util';
import { fileURLToPath } from 'node:url';

const execFileAsync = promisify(execFile);

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const ASSET_DIR = path.join(ROOT, 'asset');
const SQL_OUT = path.join(ROOT, 'src', 'main', 'resources', 'sql', 'data.sql');

const CDN = 'https://cdn.akamai.steamstatic.com/steam/apps';
const STORE = 'https://store.steampowered.com';
const CC = 'cn';
const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36';

// 首页轮播（精选推荐）顺序
const FEATURED = [2358720, 1086940, 1245620, 1091500, 1174180, 1623730, 1903340, 2001120, 292030, 990080];

// 抓取的游戏列表（Steam appid），无效 / 非 game 类型的 id 会被自动跳过
const APP_IDS = [
  // 3A / 单机大作
  2358720, 1086940, 1245620, 1091500, 1174180, 1623730, 1903340, 2001120, 292030, 990080,
  814380, 374320, 1593500, 1888930, 1817070, 2215430, 1259420, 2050650, 1196590, 582010,
  2246340, 2130700, 489830, 377160, 271590, 620, 400, 220, 546560, 812760,
  // 独立游戏
  367520, 261570, 588650, 268910, 413150, 105600, 322330, 1145360, 632470, 435150,
  221380, 892970, 1966720, 2321470, 1083270, 431960, 646570, 1092790, 753640, 1332010,
  962130, 648800, 1326470, 251570, 108600, 1691940, 391540, 1150690, 1313140, 1809540,
  1627720, 1794680, 2379780, 1868140, 1292830, 264710, 275850,
  // 策略 / 模拟
  281990, 394360, 1158310, 1295660, 294100, 323190, 319630,
  // 多人 / 免费游玩
  730, 570, 440, 550, 4000, 252490, 578080, 359550, 1172470, 1085660,
  230410, 238960, 2694490, 1203220, 1222700, 2767030, 2507950, 2073850, 2139460,
  // 2025 新作
  3489700, 2622380, 2277560, 1779580, 3241660,
];

// 明确不收录的 appid（已下架的版本、冷门/质量差的条目）
const SKIP = new Set([221380, 1083270]);

// 每款游戏下载的 CDN 图片（相对 steam/apps/<appid>/）
const CAPSULES = [
  'header.jpg',
  'header_292x136.jpg',
  'capsule_231x87.jpg',
  'capsule_184x69.jpg',
  'library_600x900.jpg',
  'library_hero.jpg',
  'logo.png',
];
const SCREENSHOT_COUNT = 3;
const IMAGE_CONCURRENCY = 10;
const META_CONCURRENCY = 4;

// 评测概括对应的大致好评比例
const REVIEW_RATIO = {
  '好评如潮': 0.97, '特别好评': 0.9, '多半好评': 0.78, '褒贬不一': 0.58,
  '多半差评': 0.3, '特别差评': 0.18, '差评如潮': 0.08,
};

/* ---------------------------------- 工具函数 ---------------------------------- */

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

/**
 * 请求商店接口的文本/JSON（统一走系统 curl：本机 Node 直连 store.steampowered.com 会连接超时，curl 稳定）
 */
async function fetchWithRetry(url, { retries = 4, as = 'text' } = {}) {
  let lastErr;
  for (let i = 0; i < retries; i++) {
    try {
      const { stdout } = await execFileAsync(
        'curl.exe',
        ['-s', '-L', '--compressed', '--max-time', '45', '--retry', '2', '--retry-delay', '2',
          '-A', UA, '-H', 'Accept-Language: zh-CN,zh;q=0.9', url],
        { maxBuffer: 64 * 1024 * 1024, timeout: 120000 },
      );
      if (!stdout) throw new Error('empty response');
      if (as === 'json') {
        try {
          return JSON.parse(stdout);
        } catch {
          throw new Error('非 JSON 响应（可能触发限流）');
        }
      }
      return stdout;
    } catch (e) {
      lastErr = e;
      await sleep(4000 * (i + 1));
    }
  }
  throw new Error(`${url} 请求失败：${lastErr.message}`);
}

async function download(url, file) {
  if (fs.existsSync(file) && fs.statSync(file).size > 200) return 'skip';
  for (let i = 0; i < 3; i++) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 60000);
    try {
      const res = await fetch(url, { signal: controller.signal, headers: { 'User-Agent': UA } });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const buf = Buffer.from(await res.arrayBuffer());
      if (buf.length < 200) throw new Error('too small');
      fs.writeFileSync(file, buf);
      return 'ok';
    } catch (e) {
      await sleep(1500 * (i + 1));
    } finally {
      clearTimeout(timer);
    }
  }
  // 回退 curl
  try {
    await execFileAsync(
      'curl.exe',
      ['-s', '-L', '--max-time', '120', '--retry', '2', '-A', UA, '-o', file, url],
      { timeout: 200000 },
    );
    if (fs.existsSync(file) && fs.statSync(file).size > 200) return 'ok';
    fs.rmSync(file, { force: true });
  } catch { /* 忽略 */ }
  console.warn(`  [图片失败] ${url}`);
  return 'fail';
}

async function pool(tasks, limit, worker) {
  const queue = [...tasks];
  const results = [];
  const runners = Array.from({ length: Math.min(limit, queue.length) }, async () => {
    while (queue.length) {
      const t = queue.shift();
      results.push(await worker(t));
    }
  });
  await Promise.all(runners);
  return results;
}

function stripHtml(html) {
  if (!html) return '';
  return html
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/(p|div|li|h[1-6]|ul|ol|tr)>/gi, '\n')
    .replace(/<li[^>]*>/gi, '• ')
    .replace(/<[^>]+>/g, '')
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'")
    .replace(/\r/g, '')
    .replace(/[ \t]+\n/g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim();
}

function sql(v) {
  if (v === null || v === undefined) return 'NULL';
  if (typeof v === 'number') return String(v);
  return "'" + String(v).replace(/\\/g, '\\\\').replace(/'/g, "''").replace(/\0/g, '') + "'";
}

/* ---------------------------------- 抓取逻辑 ---------------------------------- */

async function fetchApp(appid) {
  const cn = await fetchWithRetry(`${STORE}/api/appdetails?appids=${appid}&cc=${CC}&l=schinese`, { as: 'json' });
  const data = cn?.[appid];
  if (!data?.success || !data.data) throw new Error('appdetails 无数据');
  const d = data.data;
  if (d.type !== 'game') throw new Error(`类型为 ${d.type}，跳过`);

  // 热门标签 + 评测摘要（来自商店页面的悬浮卡片接口，很轻量）
  // 例：<span class="game_review_summary positive">好评如潮</span> (764,453 篇评测)
  let tags = [];
  let reviewDesc = '';
  let reviewCount = 0;
  try {
    const html = await fetchWithRetry(`${STORE}/apphoverpublic/${appid}?l=schinese&cc=${CC}`);
    const re = /<div class="app_tag">\s*([^<]+?)\s*<\/div>/g;
    let m;
    while ((m = re.exec(html)) && tags.length < 10) tags.push(m[1].trim());
    const rm = /game_review_summary[^>]*>\s*([^<]+?)\s*<\/span>\s*\(\s*([\d,]+)\s*篇评测/.exec(html);
    if (rm) {
      reviewDesc = rm[1].trim();
      reviewCount = Number(rm[2].replace(/,/g, ''));
    }
  } catch { /* 忽略 */ }
  const reviewTotal = d.recommendations?.total || reviewCount;

  let price = null;
  let originalPrice = null;
  let discount = 0;
  if (d.is_free) {
    price = 0; originalPrice = 0; discount = 0;
  } else if (d.price_overview) {
    price = d.price_overview.final / 100;
    originalPrice = d.price_overview.initial / 100;
    discount = d.price_overview.discount_percent || 0;
  } else {
    // 国区未定价（锁区）的游戏：用美区美元价粗略折算
    try {
      const us = await fetchWithRetry(`${STORE}/api/appdetails?appids=${appid}&cc=us&l=english&filters=price_overview`, { as: 'json' });
      const po = us?.[appid]?.data?.price_overview;
      if (po) {
        price = Math.round((po.final / 100) * 7.2);
        originalPrice = Math.round((po.initial / 100) * 7.2);
        discount = po.discount_percent || 0;
      }
    } catch { /* 忽略 */ }
  }

  // 发行日期 "2024 年 8 月 20 日" → 时间戳；"即将推出"/"2026 年第一季度" 等无法解析则为 null
  let releaseTs = null;
  const dm = /^(\d{4})\s*年\s*(\d{1,2})\s*月\s*(\d{1,2})\s*日/.exec(d.release_date?.date || '');
  if (dm) releaseTs = Math.floor(new Date(+dm[1], +dm[2] - 1, +dm[3]).getTime() / 1000);
  // 没有价格信息（锁区 / 未定价）的游戏无法售卖，直接跳过
  if (price === null) throw new Error('该区域无价格信息');
  const screenshots = (d.screenshots || []).slice(0, SCREENSHOT_COUNT).map((s) => s.path_full);

  return {
    id: appid,
    name: d.name,
    type: d.type,
    shortDesc: d.short_description || '',
    about: stripHtml(d.detailed_description || d.about_the_game || ''),
    developer: (d.developers || []).join(', '),
    publisher: (d.publishers || []).join(', '),
    price,
    originalPrice,
    discount,
    isFree: d.is_free ? 1 : 0,
    releaseDate: d.release_date?.date || '',
    releaseTs,
    comingSoon: d.release_date?.coming_soon ? 1 : 0,
    genres: (d.genres || []).map((g) => g.description).join(','),
    categories: (d.categories || []).slice(0, 10).map((c) => c.description).join(','),
    tags: tags.join(','),
    platforms: ['windows', 'mac', 'linux'].filter((p) => d.platforms?.[p]).join(','),
    metacritic: d.metacritic?.score ?? null,
    reviewDesc,
    // 评测总数优先取 appdetails 的全语言统计；正/负数按概括对应的比例估算（仅用于展示好评条）
    reviewTotal,
    reviewPositive: Math.round(reviewTotal * (REVIEW_RATIO[reviewDesc] ?? 0.9)),
    reviewNegative: reviewTotal - Math.round(reviewTotal * (REVIEW_RATIO[reviewDesc] ?? 0.9)),
    screenshots,
  };
}

/* ---------------------------------- 主流程 ---------------------------------- */

async function main() {
  fs.mkdirSync(ASSET_DIR, { recursive: true });
  fs.mkdirSync(path.dirname(SQL_OUT), { recursive: true });

  const games = [];
  const imageTasks = [];
  const skipped = [];

  console.log(`开始抓取 ${APP_IDS.length} 款游戏（并发 ${META_CONCURRENCY}）...`);
  await pool(APP_IDS, META_CONCURRENCY, async (appid) => {
    if (SKIP.has(appid)) return;
    try {
      const g = await fetchApp(appid);
      g.featured = FEATURED.includes(appid) ? 1 : 0;
      g.sort = g.featured ? FEATURED.length - FEATURED.indexOf(appid) : 0;
      games.push(g);
      console.log(`✓ ${appid} ${g.name}  ¥${g.price ?? '-'}${g.discount ? ` (-${g.discount}%)` : ''}  [${g.reviewDesc}]`);

      const dir = path.join(ASSET_DIR, String(appid));
      fs.mkdirSync(dir, { recursive: true });
      for (const f of CAPSULES) {
        imageTasks.push({ url: `${CDN}/${appid}/${f}`, file: path.join(dir, f) });
      }
      g.screenshots.forEach((url, i) => {
        imageTasks.push({ url, file: path.join(dir, `screenshot_${i + 1}.jpg`) });
      });
      g.screenshots = g.screenshots.map((_, i) => `${appid}/screenshot_${i + 1}.jpg`);
    } catch (e) {
      skipped.push(appid);
      console.warn(`✗ ${appid} 跳过：${e.message}`);
    }
  });
  // 保持与 APP_IDS 一致的顺序
  games.sort((a, b) => APP_IDS.indexOf(a.id) - APP_IDS.indexOf(b.id));

  console.log(`\n元数据完成：${games.length} 款，开始下载 ${imageTasks.length} 张图片...`);
  let done = 0;
  await pool(imageTasks, IMAGE_CONCURRENCY, async (t) => {
    await download(t.url, t.file);
    done++;
    if (done % 50 === 0) console.log(`  已下载 ${done}/${imageTasks.length}`);
  });

  // 生成 SQL
  const cols = ['id', 'name', 'short_desc', 'about', 'developer', 'publisher', 'price', 'original_price',
    'discount', 'is_free', 'release_date', 'release_ts', 'coming_soon', 'genres', 'categories', 'tags', 'platforms',
    'metacritic', 'review_desc', 'review_total', 'review_positive', 'review_negative', 'screenshots', 'featured', 'sort_order'];
  const rows = games.map((g) => {
    const vals = [
      g.id, g.name, g.shortDesc, g.about, g.developer, g.publisher, g.price, g.originalPrice,
      g.discount, g.isFree, g.releaseDate, g.releaseTs, g.comingSoon, g.genres, g.categories, g.tags, g.platforms,
      g.metacritic, g.reviewDesc, g.reviewTotal, g.reviewPositive, g.reviewNegative, JSON.stringify(g.screenshots),
      g.featured, g.sort,
    ].map(sql).join(',');
    return `(${vals})`;
  });
  const sqlText = [
    '-- 由 tools/fetch-steam-assets.mjs 自动生成，请勿手改；重新抓取请直接再运行脚本',
    '-- 数据来源：Steam 公开商店接口（国区价格、简体中文文案），仅供学习使用',
    'SET NAMES utf8mb4;',
    'USE `java2026`;',
    '',
    'DELETE FROM `game`;',
    '',
    `INSERT INTO \`game\` (${cols.map((c) => `\`${c}\``).join(', ')}) VALUES`,
    rows.join(',\n'),
    ';',
    '',
  ].join('\n');
  fs.writeFileSync(SQL_OUT, sqlText, 'utf8');

  console.log(`\n完成：${games.length} 款游戏，图片位于 asset/，SQL 写入 ${path.relative(ROOT, SQL_OUT)}`);
  if (skipped.length) console.log(`跳过的 appid：${skipped.join(', ')}`);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
