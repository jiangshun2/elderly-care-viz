# Code Wiki · 社区养老服务与健康监测可视化系统

> 本目录是项目的结构化代码百科，面向**接手开发、联调、部署与代码评审**的读者。
> 内容以当前仓库代码为准（前端 `src/`、后端 `server/`、数据库 `server/db/`、脚本 `scripts/`）。

## 1. 项目是什么

一套面向社区养老服务机构的「数据驾驶舱 + 服务门户」系统：

- **社区工作台**：老人健康指标、服务需求、紧急事件、服务人员分布与响应、老人档案、数据驾驶舱六大分析页面，共 35 张 ECharts 图表与 6 张数据表格。
- **养老服务门户**：找养老院、老年大学、养老保健品、机构入驻、养老咨询，访客可浏览。
- **治理能力**：账号与模块授权、养老机构入驻审核、CSV 导入 / 受控导出与审批、字段级权限、关键操作审计、SSE 实时事件流、超时升级与送达确认。
- **两种运行形态**：内置 Mock 数据的纯前端静态演示；或 Vue 前端 + Spring Boot + MySQL 的真实全栈运行。

## 2. 技术栈速览

| 层 | 选型 |
| --- | --- |
| 前端框架 | Vue 3.5（`<script setup>` + Composition API） |
| 构建 | Vite 5（`@` 别名、SCSS 变量自动注入、`/api` 代理） |
| 状态 | Pinia 2（社区、时间范围、授权、待办、刷新信号） |
| 路由 | Vue Router 4（**hash 模式** + 嵌套布局 + 全局守卫） |
| UI | Element Plus 2.14（中文语言包） |
| 图表 | ECharts 5.5（按需注册 + `care` / `care-dark` 自定义主题） |
| 请求 | axios 1.7 + 自定义 Mock adapter |
| 后端 | Spring Boot 3.3.5 / JDK 21 / Maven |
| 持久层 | MyBatis-Plus 3.5.9 + MySQL 8.0 |
| 接口文档 | Knife4j 4.5 + springdoc 2.3（`/doc.html`） |
| 邮件 | spring-boot-starter-mail（SMTP，配置全部来自环境变量） |

## 3. 仓库结构

```text
个人项目/
├── index.html                  # 入口 HTML，内联脚本预置明暗主题
├── vite.config.js              # 别名、SCSS 注入、dev server 与 /api 代理
├── .env.development            # VITE_USE_MOCK / API 基地址 / 超时
├── package.json
├── src/                        # Vue 3 前端
│   ├── main.js                 # 应用入口
│   ├── App.vue
│   ├── api/
│   │   ├── endpoints.js        # 后端接口对照表（路径清单）
│   │   ├── request.js          # axios 实例、拦截器、Mock 开关
│   │   ├── query.js            # withGlobalQuery 注入全局筛选
│   │   ├── modules/            # 业务 API 封装（auth/overview/health/...）
│   │   └── mock/               # Mock 适配器、固定种子数据、社区列表
│   ├── components/             # 通用组件
│   ├── composables/            # useTheme / usePageLoad / usePanelLoads
│   ├── layouts/                # BasicLayout + SideNav + TopBar
│   ├── router/index.js         # 路由表与鉴权守卫
│   ├── stores/app.js           # 全局 Pinia store
│   ├── styles/                 # 设计令牌、主题、12 栅格
│   ├── utils/                  # echarts、useChart、chartOptions、authStorage
│   └── views/                  # 门户、工作台、登录注册、个人中心、社区管理
├── server/                     # Spring Boot 后端
│   ├── pom.xml
│   ├── db/                     # schema.sql、gen-data.mjs、migration、验收 SQL
│   └── src/main/
│       ├── java/com/eldercare/ # common/config/controller/service/mapper/entity/dto
│       └── resources/application.yml
├── scripts/                    # 无头验收、数据对账、插画流水线
└── docs/                       # 设计规范、功能文档、本 Wiki
```

## 4. 文档导航

| 文档 | 内容 |
| --- | --- |
| [01-架构总览.md](./01-架构总览.md) | 系统分层、请求生命周期、认证授权链路、Mock/真实模式、实时事件流、关键设计决策 |
| [02-前端设计.md](./02-前端设计.md) | 入口与路由、全局状态、API 层、页面与组件清单、组合式函数、图表与主题体系 |
| [03-后端设计.md](./03-后端设计.md) | Spring Boot 分层、鉴权拦截器、Controller/Service/Mapper 职责、导入导出、审计、SLA |
| [04-数据模型与接口.md](./04-数据模型与接口.md) | 31 张表说明、实体关系、工单/事件/随访状态机、完整接口清单与响应约定 |
| [05-运行与部署.md](./05-运行与部署.md) | 环境要求、前后端启动、数据库初始化顺序、账号创建、环境变量、验收脚本、常见问题 |

### 建议阅读路径

- **第一次接触项目**：本页 → 01 → 05（先跑起来）→ 02/03 按需深入。
- **改前端页面**：02 → 04 的接口清单 → `src/views` 对应文件。
- **改后端接口**：03 → 04 的表与状态机 → `server/.../controller` 与 `service`。
- **部署/排障**：05 → 01 的请求链路。

## 5. 关键事实速查

| 项 | 值 |
| --- | --- |
| 前端开发端口 | `127.0.0.1:5173`（Vite） |
| 生产预览端口 | `4173`（`npm run preview`） |
| 后端端口 | `8080` |
| MySQL 默认地址 | `127.0.0.1:3310/eldercare`，账号 `root`，口令由 `DB_PASSWORD` 注入 |
| 前端 API 基地址 | `/api/v1`，开发环境由 Vite 代理到 `127.0.0.1:8080` |
| Mock 开关 | `.env.development` 的 `VITE_USE_MOCK`（当前为 `false`，即真实后端） |
| 路由模式 | `createWebHashHistory()`，静态部署刷新不 404 |
| 登录角色 | `community_admin`（社区管理员）、`personal`（个人账号，含通过审核的机构身份） |
| 会话有效期 | 普通登录 8 小时；勾选「记住我」30 天 |
| 口令哈希 | PBKDF2（`AuthService.encodePassword`） |
| 脚本 | `server/db/gen-data.mjs`（固定种子）、`provision-user.mjs`、`scripts/verify*.mjs`、`scripts/acceptance.mjs` |

## 6. 术语表

| 术语 | 含义 |
| --- | --- |
| 社区范围 | 账号被授权的社区 ID 集合；社区管理员为全部社区 |
| 模块（module） | 后端权限单元：`overview/health/service/emergency/staff/elder/todo/export/import/audit/admin/portal/my/institution/auth` |
| 面板（panel） | 页面内一个独立数据请求区域，由 `usePanelLoads` 单独管理 loading/error |
| Mock 模式 | 前端用自定义 axios adapter 拦截请求，返回固定种子数据，不访问后端 |
| 受控导出 | 社区管理员直接导出；个人账号需申请 → 管理员审批 → 24 小时一次性令牌下载 |
| 字段级权限 | `sys_field_policy` 定义「角色 × 资源」可见字段，服务端返回前裁剪 |
| SLA | 紧急事件受理/到场时限、工单待派单/待接单时限，配置在 `application.yml` |
