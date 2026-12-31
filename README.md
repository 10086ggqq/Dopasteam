<p align="center">
  <a href="README.md">🇨🇳 简体中文</a> · <a href="README_EN.md">🇺🇸 English</a>
</p>

# DopaSteam

<p align="center">
  <img src="screenshot/home-desktop.png" alt="DopaSteam 首页" width="860" />
</p>

<p align="center">
  <a href="https://github.com/10086ggqq/DopaSteam/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow.svg" alt="License: MIT" /></a>
  <a href="https://github.com/10086ggqq/DopaSteam/stargazers"><img src="https://img.shields.io/github/stars/10086ggqq/DopaSteam?style=social" alt="GitHub Stars" /></a>
  <a href="https://github.com/10086ggqq/DopaSteam/forks"><img src="https://img.shields.io/github/forks/10086ggqq/DopaSteam?style=social" alt="GitHub Forks" /></a>
  <img src="https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.2.1" />
  <img src="https://img.shields.io/badge/Vue-3.5-4FC08D?logo=vuedotjs&logoColor=white" alt="Vue 3.5" />
  <img src="https://img.shields.io/badge/JDK-17+-EA2D2E?logo=openjdk&logoColor=white" alt="JDK 17+" />
</p>

> 一个高还原度的 Steam 商店仿站：前后端分离的全栈学习项目，覆盖「浏览 → 加购 → 结算 → 模拟支付 → 游戏库」完整购买闭环，并内置一套针对公网部署的安全加固与低配服务器（2 vCPU / 2 GiB）优化方案。

## 项目简介

DopaSteam 把 Steam 商店的界面与购买流程完整搬到了自己的前后端里：前端用 Vue 3 复刻 Steam 的视觉与交互（首页轮播、折扣货架、详情页、两步式结算页，甚至手机版的底部标签栏），后端用 Spring Boot 4 提供 REST API，数据与图片来自 Steam 公开商店，**购买流程为模拟实现，不产生任何真实扣款**。它既是一个练手的全栈项目，也是一份可以照着做的「Steam 风格界面 + 电商闭环 + 上线安全清单」参考实现。

## 功能特性

### 商店与购买

- [x] Steam 风格商店首页：全屏背景轮播、折扣货架横向翻页、胶囊卡片网格、分类精选面板、热门新品 / 热销 / 即将推出榜单标签页
- [x] 多维搜索：关键字（名称 / 标签 / 开发商）+ 类型 + 标签 + 仅特惠 + 免费游玩，6 种排序与分页
- [x] 游戏详情页：可切换截图画廊、好评率统计、热门用户标签、购买区与愿望单 / 关注 / 忽略操作
- [x] 购物车：添加、移除、清空、礼物/自用切换，与愿望单联动
- [x] 两步式结算页（独立页头）：支付信息 → 复核 + 购买，支持微信 / 支付宝 / 银联 / 信用卡，Steam 点数横幅与订户协议勾选一应俱全
- [x] 模拟支付闭环：支付成功 → 感谢购买页 → 游戏库入库 → 购买记录可查，重复购买自动拦截
- [x] 愿望单与购买记录页，头部导航实时显示购物车 / 愿望单数量

### 安全（详细测试报告见 [SECURITY_REPORT.md](SECURITY_REPORT.md)）

- [x] 登录 / 注册防暴力破解：Redis 双维度限流（同账号失败 5 次锁 10 分钟、同 IP 10 分钟 20 次），失败提示统一防账号枚举
- [x] 注册防批量：同一 IP 与设备指纹每月限注册 1 个新账号，全站用户上限 200（Service 校验 + MySQL 触发器双重兜底）
- [x] 仅信任真实连接 IP，伪造 `X-Forwarded-For` 无效；登录态只认请求头，Cookie 不参与鉴权（消除 CSRF 面）
- [x] 全站查询预编译参数绑定，排序字段白名单；后台管理接口基于角色权限，普通用户越权操作一律 403
- [x] 通过 23 项自动化安全测试：SQL 注入、越权、XSS、CSRF、目录遍历、敏感信息泄露等全部拦截

### 移动端与部署

- [x] 安卓 / 手机浏览器适配（≤900px）：Steam 手机版同款顶栏（购物车角标 / 搜索 / 头像菜单）、抽屉菜单、底部标签栏
- [x] 横向轮播与货架支持触屏惯性滑动、鼠标拖拽（带指针捕获）与可拖动进度条
- [x] 2 vCPU / 2 GiB 低配服务器优化：接口字段瘦身 + Gzip + 首页 30 秒缓存，实测后端 Java 进程内存约 276 MB
- [x] 一键云部署：`install.sh` 自动安装 Java / MySQL / Redis / Nginx，配置低内存参数并托管 systemd 服务

## 快速开始

### 环境要求

| 依赖 | 版本要求 |
| --- | --- |
| JDK | 17 或更高 |
| MySQL | 8.0（兼容 MariaDB 10.6+） |
| Redis | 6.0+ |
| Node.js | 18.0+（建议 20 LTS） |
| Maven | 3.8+（也可直接用 IDE 运行） |

<<<<<<< HEAD
### 1. 克隆项目

```bash
git clone https://github.com/10086ggqq/DopaSteam.git
cd DopaSteam
```

### 2. 初始化数据库

全新数据库只需执行一个脚本（包含 `user` 完整建表、全部业务表、200 人上限触发器、86 款游戏数据）：

```bash
mysql -u root -p < deploy/init-db.sql
```

### 3. 配置并启动后端

```bash
# 从模板创建本地配置（已加入 .gitignore，不会上传真实密码）
copy src\main\resources\application-dev.example.yml src\main\resources\application-dev.yml
# 编辑 application-dev.yml，把 DB_PASSWORD 默认值改成你本机的 MySQL 密码

# 启动后端（默认端口 8080，接口前缀 /api）
mvn spring-boot:run
```

> 也可以在 IDE 中直接运行 `DemoApplication`。Redis 与 MySQL 保持运行即可，密码同样可通过环境变量 `DB_PASSWORD`、`REDIS_PASSWORD` 注入。

### 4. 启动前端

```bash
cd Frontend
npm install
npm run dev
```

打开 <http://127.0.0.1:5173> 即可（开发服务器自动把 `/api` 代理到 8080）。测试账号：`zhangsan` / `123456`。

> **图片资产说明**：游戏图片目录 `asset/` 因体积与版权不入 Git。克隆后页面暂无图片时，运行 `node tools/fetch-steam-assets.mjs` 可从 Steam 公开接口重新抓取并生成游戏数据。

## 技术栈

| 技术 | 用途 | 版本 |
| --- | --- | --- |
| Java | 后端运行时 | 17+ |
| Spring Boot | 后端框架（Web / 校验 / 事务） | 4.2.1 |
| MyBatis-Plus | ORM 与分页插件 | 3.5.19 |
| Sa-Token | 登录认证、角色权限 | 1.46.0 |
| MySQL | 业务数据库 | 8.0（兼容 MariaDB 10.6+） |
| Redis | 会话存储与登录限流 | 6.0+ |
| Hutool | BCrypt 加密等工具集 | 5.8.16 |
| Vue 3 | 前端框架（Composition API） | 3.5 |
| Vite | 前端构建与开发服务器 | 6 |
| Pinia | 前端状态管理 | 2.x |
| Vue Router | 前端路由与登录守卫 | 4.x |

## 项目结构

```text
DopaSteam/
├── Frontend/                       # 前端（Vue 3 + Vite，前后端分离）
│   ├── src/
│   │   ├── components/             # GlobalHeader / StoreFooter / PriceBlock / 结算页头等组件
│   │   ├── pages/                  # 首页、详情、购物车、结算、游戏库等页面
│   │   ├── stores/                 # Pinia 全局状态（登录态与数量徽标）
│   │   ├── api/                    # axios 封装与接口定义
│   │   ├── directives/             # v-h-scroll 横向滑动（触屏 + 鼠标拖拽 + 惯性）
│   │   ├── composables/            # useIsMobile 等组合式函数
│   │   ├── utils/                  # 价格格式化、设备指纹（Canvas/WebGL 哈希）
│   │   ├── styles/                 # Steam 风格设计令牌与全局样式
│   │   └── router/                 # 路由表与登录守卫
│   ├── public/                     # 图标等静态资源
│   └── vite.config.js              # 开发代理 /api → 127.0.0.1:8080
├── src/main/java/com/example/demo/
│   ├── controller/                 # REST 接口（用户 / 游戏 / 购物车 / 愿望单 / 订单）
│   ├── service/                    # 业务逻辑与实现（含限流、缓存、支付校验）
│   ├── mapper/                     # MyBatis-Plus Mapper
│   ├── entity/                     # 数据库实体
│   ├── config/                     # Sa-Token 过滤器、CORS 白名单、Redis、分页插件
│   ├── handler/                    # 全局异常脱敏、字段自动填充
│   └── common/                     # 统一返回结构 Result
├── src/main/resources/
│   ├── sql/                        # schema.sql / data.sql（86 款游戏数据）
│   └── application*.yml            # 公共 / dev / prod 多环境配置
├── tools/                          # 数据抓取、业务联调、注册限制、安全测试脚本
├── deploy/                         # 云服务器一键部署（install.sh / init-db.sql / Nginx 配置）
├── asset/                          # Steam 游戏图片（本地下载，不入 Git）
├── screenshot/                     # 项目运行截图
└── SECURITY_REPORT.md              # 安全测试与整改报告（23 项测试全通过）
```

## 效果截图

<table>
  <tr>
    <td width="50%"><img src="screenshot/cart-desktop.png" alt="桌面端购物车" /><p align="center">桌面端购物车</p></td>
    <td width="50%"><img src="screenshot/checkout-review.png" alt="结算复核页" /><p align="center">两步式结算 · 复核 + 购买</p></td>
  </tr>
  <tr>
    <td width="50%"><img src="screenshot/purchase-success.png" alt="感谢购买页" /><p align="center">模拟支付完成</p></td>
    <td width="50%"><img src="screenshot/home-mobile.png" alt="移动端首页" /><p align="center">移动端首页（横向轮播）</p></td>
  </tr>
  <tr>
    <td colspan="2"><img src="screenshot/cart-mobile.png" alt="移动端购物车" /><p align="center">移动端购物车（单列堆叠布局）</p></td>
  </tr>
</table>

## License

本项目代码基于 [MIT License](LICENSE) 开源。

> **素材版权声明**：页面中展示的游戏图片、名称、简介与价格来自 Steam 公开商店，版权归 Valve Corporation 及各发行商所有。本项目仅供学习与演示，请勿用于商业用途或大规模公开分发。

## 贡献指南

欢迎提 Issue 与 PR！

**提交 Issue**，请选择对应类型并包含：

- Bug 报告：复现步骤、期望结果、实际结果、运行环境（JDK / Node / MySQL 版本），可附控制台日志
- 功能建议：说明使用场景与期望的交互方式

**提交 Pull Request**：

1. Fork 本仓库到你自己的账号
2. 从 `main` 创建功能分支：`git checkout -b feat/your-feature`
3. 提交改动（建议遵循约定式提交：`feat:` / `fix:` / `docs:`）
4. Push 到你的 Fork 并发起 Pull Request，描述改动内容与自测结果（附截图更佳）
5. 等待 Review，根据意见修改后合并

> 提交前请确保 `mvn -Dmaven.test.skip=true package` 与 `cd Frontend && npm run build` 均可通过。
=======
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
>>>>>>> c40e68cc0f379e566738ab63d844cae15681356e
