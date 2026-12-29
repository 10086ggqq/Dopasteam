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
