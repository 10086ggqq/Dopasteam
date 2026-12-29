# DopaSteam —— 仿 Steam 商店（假装购买 Steam 游戏）

前后端分离：后端沿用原练习架构（Spring Boot + MyBatis-Plus + Sa-Token + Redis），前端为独立的 Vue 3 项目，二者只通过 `/api` 接口交互。

## 目录结构

| 路径 | 说明 |
| --- | --- |
| `src/main/java/com/example/demo/` | 后端（分层不变：common / config / controller / entity / handler / mapper / service / util） |
| `Frontend/` | 前端（Vue 3 + Vite + Vue Router + Pinia + axios） |
| `asset/<appid>/` | 来自 Steam CDN 的真实游戏图片，后端映射为 `/api/asset/**` 提供给前端 |
| `src/main/resources/sql/schema.sql` | 建表脚本（含给原 `user` 表补充 username / password 字段） |
| `src/main/resources/sql/data.sql` | 游戏数据（86 款，由抓取脚本生成） |
| `tools/fetch-steam-assets.mjs` | 抓取脚本：从 Steam 公开接口拉取游戏图片与元数据 |
| `tools/smoke-test.mjs` | 接口联调脚本（登录 → 加购 → 结算 → 支付 → 游戏库） |
| `tools/security-test.mjs` | 安全专项测试脚本（SQL 注入、防爆破、越权、CSRF、参数校验等，见 [SECURITY_REPORT.md](SECURITY_REPORT.md)） |
| `tools/register-limit-test.mjs` | 注册限制测试脚本（IP / 设备每月限 1 个、200 人上限、触发器兜底，测完自动清理测试数据） |

## 启动步骤

1. **MySQL**：在 `java2026` 库执行 `schema.sql`，再执行 `data.sql`（本机已执行过）。
2. **Redis**：保持运行（`127.0.0.1:6379`，db 1）。
3. **后端**：IDE 中运行 `DemoApplication`，或命令行 `mvn spring-boot:run`，地址 `http://localhost:8080/api`。
4. **前端**：
   ```bash
   cd Frontend
   npm install
   npm run dev
   ```
   打开 http://127.0.0.1:5173 （开发服务器会把 `/api` 代理到后端 8080）。
5. **账号**：在页面注册，或使用测试账号 `zhangsan / 123456`。

生产部署（腾讯云）前请务必阅读 **[安全测试与整改报告（SECURITY_REPORT.md）](SECURITY_REPORT.md)** 第六节的上线安全清单（安全组只开放 80/443/受限 22，MySQL/Redis 不暴露公网并设置强密码，使用 `prod` profile 与环境变量注入密码，通过 Nginx 同源反代并传递 `X-Real-IP` / `X-Forwarded-For`）。

本地开发可直接 `npm run build` 生成 `Frontend/dist` 部署测试，开发环境默认仍用 `dev` profile（`npm run dev` 代理 `/api` 到 8080）。

## 功能

- 注册 / 登录 / 退出（Sa-Token，密码 BCrypt 加密）
- 注册防批量限制：同一 IP 一个月内限注册 1 个新账号、同一台设备（设备指纹 + 设备 Cookie 双重识别）一个月内限 1 个；数据库 `user` 表总人数最多 200（Service 校验 + MySQL 触发器 `trg_user_max200_insert` 双重兜底）
- 首页：轮播、特惠货架、胶囊网格、探索队列、分类面板、榜单标签页
- 搜索：关键字、类型、标签、仅特惠 / 免费、排序、分页
- 游戏详情：截图、简介、评测概括、标签、购买区
- 愿望单、购物车、结算（模拟支付，独立结账页头：支付信息 → 复核 + 购买）、感谢购买页、游戏库、购买记录
- 品牌标识为 DOPASTEAM；兼容安卓 / 手机浏览器（≤900px 自动切换移动端布局：顶部搜索条、菜单面板、底部标签栏、横向滑动卡片）

## 主要接口

| 方法 | 路径 | 说明 | 需登录 |
| --- | --- | --- | --- |
| POST | `/user/register` `/user/doLogin` `/user/logout` | 注册 / 登录 / 退出 | 否 |
| GET | `/user/me` | 当前登录状态与数量 | 否 |
| GET | `/game/home` | 首页各区块数据 | 否 |
| GET | `/game/page` | 游戏分页搜索 | 否 |
| GET | `/game/{id}` `/game/filters` | 详情 / 筛选项 | 否 |
| GET/POST/DELETE | `/cart`、`/cart/{gameId}`、`/cart/count` | 购物车 | 是 |
| GET/POST/DELETE | `/wishlist`、`/wishlist/{gameId}`、`/wishlist/count` | 愿望单 | 是 |
| POST | `/order/checkout` | 结算购物车生成订单 | 是 |
| POST | `/order/{id}/pay` | 模拟支付，游戏入库 | 是 |
| GET | `/order` `/order/{id}` `/order/library` | 订单与游戏库 | 是 |

## 重新抓取游戏数据

```bash
node tools/fetch-steam-assets.mjs   # 图片到 asset/，SQL 写入 src/main/resources/sql/data.sql
```
脚本内可修改 `APP_IDS`（游戏列表）与 `FEATURED`（首页轮播）。

## 上传 GitHub 前须知

- 仓库根目录的 `.gitignore` 已排除隐私与不宜公开的内容：`application-dev.yml`（含真实数据库密码）、`SECURITY_REPORT.md` 与 `security-*.json`（内部安全分析）、`asset/`（Steam 版权图片且体积大）、`target/`、`node_modules/`、IDE 配置等。如确需上传某项，自行从 `.gitignore` 中删除对应行。
- 首次克隆到新机器：复制 `src/main/resources/application-dev.example.yml` 为 `application-dev.yml` 并填入你本地的数据库密码（或设置环境变量 `DB_PASSWORD`）。
- 运行 `tools/` 下的测试脚本前需先设置数据库密码环境变量：`set MYSQL_PWD=你的数据库密码`（脚本不再硬编码密码）。

## 说明

- 游戏图片、文案、价格的版权归 Valve 及各发行商所有，本项目仅用于本地学习，请勿商用或公开部署。
- Steam 官方字体 Motiva Sans 由前端从 Steam CDN 在线加载，不随项目分发；断网时会退回到系统中文字体。

## 注册限制与本地测试提示

- 规则只统计“注册时记录了 IP / 设备指纹的新账号”（历史老账号这两列为 `NULL`，不会占用你的注册名额）。一个月按自然月计算（`当前时间 - 1 个月`）。
- 本地直连默认只认真实 TCP 连接 IP（`request.getRemoteAddr()`），伪造 `X-Forwarded-For` 无效；若以后部署在 Nginx 等反向代理之后，把 `application-dev.yml` 中的 `app.trust-proxy` 改为 `true`。
- **注意**：在本机测试时，你在浏览器上成功注册 1 个新账号后，本机 `127.0.0.1` 这台设备本月就不能再注册第 2 个了（页面会给出提示）。如果想立刻重测，可在数据库删除刚注册的测试账号：
  `DELETE FROM java2026.user WHERE username = '你的测试账号';`
- 若是从旧库升级（`user` 表还没有 `register_ip` / `register_device` 列和触发器），执行 `src/main/resources/sql/user-register-limit.sql` 即可。
