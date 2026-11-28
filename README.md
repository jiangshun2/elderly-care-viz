# 社区养老服务与健康监测可视化系统（前端）

面向社区养老服务机构的数据可视化驾驶舱。围绕 **老人健康指标、服务需求、紧急事件、服务人员分布与响应时间** 五大分析维度构建六大业务页面。

前端为 Vue 3 数据工作台；后端为 **Spring Boot 3 + MyBatis-Plus + MySQL 8** 服务（`server/` 目录），提供统计 API 与真实模式登录/授权基础。前端 Mock 层完整保留，可切回离线演示。

## 在线预览（静态演示站）

- 地址：<https://37l9lop7qg0d0yrzm7x.traesite.cn>
- 形态：Vue 3 前端静态构建 + 内置 Mock 数据（`VITE_USE_MOCK=true`），hash 路由直接刷新不会 404；不依赖后端，也无需登录。
- 可用范围：六个数据工作台页面（驾驶舱、健康、服务需求、紧急事件、人员分布、老人档案）与养老服务门户（机构 / 课程 / 产品 / 咨询）的全部图表、列表与筛选交互；明暗主题切换；侧栏折叠与响应式布局。
- 不可用范围（依赖 Spring Boot + MySQL）：账号登录与邮箱验证码注册、看板 CSV 导入 / 导出及导出审批、社区管理与审计、SSE 实时告警、个人中心。页面数据为固定演示数据，刷新后不保留修改。
- 本地预览：`npm install && npm run dev`（<http://localhost:5173>）；或 `npm run preview` 预览生产构建。

## 近期能力更新（2026-11）

- **邮箱注册**：注册页通过邮箱获取 6 位验证码（5 分钟有效、单邮箱 60 秒冷却、每日 10 次上限），SMTP 主机、账号与授权码全部来自环境变量，仓库不保存任何邮箱凭据。
- **看板 CSV 导入 / 导出**：健康指标与人员分布看板支持模板下载、逐行校验、错误行号与原因回显；导出沿用字段白名单、岗位权限与审批留痕，UTF-8 BOM 兼容 Excel。
- **明暗主题**：全局主题切换，首屏在脚本加载前预置主题避免白闪，图表与表格同步换色。
- **侧栏结构**：导航分组与折叠态弹出层重做，折叠后菜单项文字不再截断。
- **待办口径**：待办红点与紧急事件 / 工单台账共用同一状态集合，切换社区与时间范围后同步刷新，红点数量与列表一致。

## 技术栈

| 能力 | 选型 |
| --- | --- |
| 框架 | Vue 3.5（`<script setup>` + Composition API） |
| 构建 | Vite 5（`@` 别名、SCSS 变量自动注入） |
| 图表 | ECharts 5.5（按需引入 + 自定义 `care` 主题） |
| 状态 | Pinia（社区筛选、时间范围、告警、刷新信号） |
| 路由 | Vue Router 4（hash 模式 + 嵌套布局） |
| UI | Element Plus（表格、筛选、进度、评分等） |
| 请求 | axios 1.7 + **自定义 Mock adapter** |

后端（`server/`）：

| 能力 | 选型 |
| --- | --- |
| 框架 | Spring Boot 3.3.5 / JDK 21 |
| 持久层 | MyBatis-Plus 3.5.9（`spring-boot3-starter` + `jsqlparser` 分页插件） |
| 数据库 | MySQL 8.0（13 张原有业务表 + 2 张认证表 + 1 张事件处置历史表 + 2 张健康随访表 + 1 张工单操作历史表，InnoDB / utf8mb4） |
| 文档 | Knife4j 4.5 + springdoc 2.3（`/doc.html`） |
| 构建 | Maven，产物为可执行 jar |

## 功能模块

| 页面 | 路由 | 核心可视化 |
| --- | --- | --- |
| 数据驾驶舱 | `/dashboard` | 6 张 KPI 卡、风险分级环形图、生命体征仪表、慢病 TOP6、需求/供给双轴趋势、事件类型玫瑰图、24h 时段柱状、人员配备散点、响应时长趋势、高危老人表 |
| 健康指标分析 | `/health` | 指标异常率/人数双轨趋势、慢病构成、年龄段柱线组合、年龄段雷达、社区异常率排行、社区散点、异常指标明细表（可搜索） |
| 服务需求分析 | `/service` | 需求/满足缺口堆叠柱+线、类型构成环形、类型排行、社区供需缺口正负条、星期×时段热力图、满意度雷达、评价分布、评价列表、工单明细表 |
| 紧急事件监测 | `/emergency` | 响应时长双轴趋势、事件类型环形、24h 高发时段、处置漏斗、月度类型堆叠、实时事件台账（按级别过滤） |
| 人员分布与响应 | `/staff` | 社区人员配置双柱+覆盖率折线、岗位构成环形、响应时长箱线图、负荷-满意度散点、技能雷达、人员档案表 |
| 老人健康档案 | `/archive` | 居住方式环形、年龄段柱状、慢病标签 TOP8、老人档案表（社区/姓名过滤、指标异常标红） |

全站共 **35 张 ECharts 图表 + 6 张数据表格**，统一使用 `PanelBox` / `StatCard` / `ChartBox` 三个基础组件与 12 栅格布局。

## 目录结构

```
├── index.html
├── vite.config.js            # 别名 / SCSS 变量注入 / dev server
├── .env.development          # 接口开关与基地址
├── scripts/
│   └── verify.mjs            # puppeteer 无头验收脚本（逐页截图 + 报错统计 + 尺寸自适应校验）
└── src/
    ├── main.js               # 入口：Pinia / Router / Element Plus(zhCn)
    ├── App.vue
    ├── api/
    │   ├── endpoints.js      # ★ 后端接口对照表（唯一权威清单）
    │   ├── request.js        # axios 封装：拦截器、响应解包、Mock 开关
    │   ├── modules/          # 业务 API 层（overview/health/service/emergency/staff/elder）
    │   └── mock/             # Mock 路由表 + 固定种子数据生成器
    ├── components/           # PanelBox / StatCard / ChartBox / AppIcon
    ├── layouts/              # BasicLayout + SideNav + TopBar
    ├── router/
    ├── stores/app.js         # 全局状态
    ├── styles/               # variables / main / grid（12 栅格）
    ├── utils/
    │   ├── echarts.js        # 按需引入 + 主题注册 + 色板
    │   ├── chartOptions.js   # 通用 option 片段（渐变/tooltip/网格/环形中心标题）
    │   └── useChart.js       # ECharts 实例管理、尺寸自适应
    └── views/                # 六大业务页面
```

后端目录：

```
server/
├── pom.xml
├── db/
│   ├── schema.sql            # 业务表、认证与治理表建表脚本 + 字典初始数据
│   ├── gen-data.mjs          # 仿真数据生成器（固定种子，可复现）
│   └── data.sql              # 生成产物（已 gitignore，随用随生成）
└── src/main/java/com/eldercare/
    ├── common/               # R 统一响应体 / 全局异常 / 数值收敛工具
    ├── config/               # MP 分页插件 / CORS / Knife4j
    ├── entity/               # 13 个实体
    ├── mapper/               # BaseMapper + 各业务域聚合 SQL
    ├── service/              # 六个业务域服务层
    └── controller/           # 7 个 Controller
```

## 快速开始

```bash
npm install
npm run dev        # http://localhost:5173
npm run build      # 产物输出到 dist/
npm run preview    # 预览生产构建
```

## 启动后端（SpringBoot + MyBatis-Plus + MySQL）

```bash
# 1. 建库建表（业务表、认证与治理表 + 字典数据）
mysql -h127.0.0.1 -P3310 -uroot -p < server/db/schema.sql

# 2. 生成仿真数据（复用固定种子，结果可复现）
node server/db/gen-data.mjs

# 3. 导入数据
mysql -h127.0.0.1 -P3310 -uroot -p eldercare < server/db/data.sql

# 4. 治理表（导出审批、字段级权限；可重复执行，新库也建议跑一遍）
mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot -p eldercare < server/db/governance-migration.sql

# 5. 交互生成初始账号口令哈希（不会写明文密码）；角色只有 community_admin / personal
node server/db/provision-user.mjs admin "社区管理员" community_admin "*"
# 个人账号可按需绑定服务人员编号，例如：node server/db/provision-user.mjs nurse01 "张护理员" personal C01 ST0001
# 不绑定人员的个人账号（如机构账号/社工），社区范围用逗号列表：node server/db/provision-user.mjs social01 "李社工" personal C01,C02
# 将程序输出的 INSERT 语句交给有权限的管理员执行。

# 6. 启动服务（数据库口令通过环境变量提供）
cd server
DB_PASSWORD=你的密码 mvn spring-boot:run
# 也可把口令写到 server/db.env.local（已被 .gitignore 的 *.local 忽略），再执行：
# set -a && . ./db.env.local && set +a && java -jar target/eldercare-server-1.0.0.jar
```

- 服务端口 `8080`，接口文档：<http://127.0.0.1:8080/doc.html>
- 连接串在 `server/src/main/resources/application.yml`，默认 `127.0.0.1:3310/eldercare`、账号 `root`，口令由环境变量 `DB_PASSWORD` 注入
- 真实模式需要先建好认证表和业务操作历史表（新库 `schema.sql` 已包含）并创建账号；没有内置默认账号/密码。旧库按 `server/db/portal-migration.sql`（要求 `sys_user.staff_id` 列已存在，即库已升级到服务工单流转版本；且必须最先执行）→ `server/db/governance-migration.sql` 顺序补跑，其余历史表已在 `schema.sql` 中，缺失时对照补建。口令哈希生成器接受至少 12 位初始密码，角色只有 `community_admin`（社区管理员）与 `personal`（个人账号）两种；个人账号可按需绑定唯一服务人员编号
- 会话令牌保存在当前浏览器会话中，8 小时过期；后端逐请求检查会话、账号启用状态、角色模块及社区筛选范围。社区受限账号必须选择其已授权社区
- 前端已把 `VITE_USE_MOCK` 置为 `false`、`vite.config.js` 已代理 `/api` → `127.0.0.1:8080`，起完后端直接 `npm run dev` 即可
- 想回到离线演示：把 `.env.development` 的 `VITE_USE_MOCK` 改回 `true`，Mock 层完整保留
- 审计与账号：登录/退出/查看老人档案详情/导出/升级/账号操作都会写入 `audit_log`；「社区管理」页只对社区管理员开放。
- 角色体系（2026-11-22 重构）：登录角色只有两类——`community_admin`（社区管理员，合并原平台运维管理员与机构负责人）与 `personal`（个人账号，合并原社区社工/一线服务/应急值班）；原健康随访、服务调度、数据分析/质控三个岗位已删除，其能力改为社区工作台模块，由社区管理员按账号授权。养老机构账号是个人账号通过入驻审核后获得的机构身份。
- 导出与审批：社区管理员可直接导出（字段白名单、上限 5000 行）；个人账号提交导出申请 → 社区管理员在「社区管理 · 导出审批」通过后拿到 24 小时有效的一次性下载链接，申请/审批/下载三步都写审计。
- 字段级权限：按「角色 × 资源 × 字段」定义可见字段（`sys_field_policy`），服务端返回前裁剪；社区管理员可在「社区管理 · 字段策略」可视化调整。
- 响应时限在 `server/src/main/resources/application.yml` 的 `eldercare.sla` 配置（按事件等级区分受理/到场分钟数，另有待派单、待接单阈值）；`GET /api/v1/todo/summary` 按当前社区实时给出待办与超时数量，顶栏「待办」入口即取自该接口

> 若 `mvn spring-boot:run` 因项目路径含中文而报「找不到主类」，改用 `mvn package -DskipTests` 后 `DB_PASSWORD=你的密码 java -jar target/eldercare-server-1.0.0.jar`。

### 前后端约定

- 统一响应体：`{ code: 0, data: {...}, message: 'ok' }`（响应拦截器已自动解包 `data`）
- 请求头：登录后拦截器自动注入 `Authorization: Bearer <token>`；令牌保存在 `sessionStorage`，退出会向后端撤销当前会话
- 查询参数：社区筛选 `community` 使用稳定社区 ID（如 `C01`），名称只用于显示；时间范围 `days`、分页 `page/size` 等由 `src/stores/app.js` 统一注入

### 接口清单（当前实现状态）

完整清单见 [`src/api/endpoints.js`](src/api/endpoints.js)，共 8 个模块 49 个 API 端点（含认证、SSE 变更流、健康随访、工单登记与履约、紧急事件处置操作和社区列表）：

| 模块 | 端点数 | 端点 |
| --- | --- | --- |
| auth | 3 | `/auth/login`、`/auth/current`、`/auth/logout` |
| overview | 6 | `/overview/kpi`、`/health-board`、`/service-board`、`/emergency-board`、`/staff-board`、`/notices` |
| health | 9 | `/health/summary`、`/indicator-trend`、`/age-profile`、`/chronic-disease`、`/community-compare`、`/risk-score`、`/abnormal-list`、`/abnormal/:id/history`、`/abnormal/:id/actions` |
| service | 12 | `/service/summary`、`/demand-trend`、`/type-rank`、`/heatmap`、`/supply-gap`、`/satisfaction`、`/order-list`、`/order-candidates`、`/orders`、`/orders/:id/staff`、`/orders/:id/history`、`/orders/:id/actions` |
| emergency | 13 | `/emergency/overview`、`/type-dist`、`/hour-dist`、`/handle-funnel`、`/response-trend`、`/event-list`、`/events/:id/responders`、`/events/:id/history`、`/events/:id/actions`、`/escalations`(GET/POST)、`/escalations/:id/ack`、`/stream` (SSE) |
| staff | 6 | `/staff/overview`、`/distribution`、`/response-time`、`/load-satisfaction`、`/skill-radar`、`/staff-list` |
| todo | 1 | `/todo/summary` |
| audit | 1 | `/audit/list` |
| admin | 3 | `/admin/users`、`/admin/users/:id/enabled`、`/admin/users/:id/reset-password` |
| export | 2 | `/export/capabilities`、`/export/{elders|orders|events}` |
| elder | 2 | `/elder/list`、`/elder/detail/:id` |

## 数据说明

- 库内为仿真数据：12 个社区、3860 名老人、132 名服务人员、约 3.3 万条工单（近 90 天）、约 2300 条紧急事件（近 180 天）、2.2 万条体征明细（近 7 天）、6480 行健康日统计（近 90 天）。
- 全部由 `server/db/gen-data.mjs` 以固定种子（`mulberry32`）生成，**同一天内重复生成结果一致**，便于演示与回归比对。
- 指标口径互相自洽：各指标异常率（收缩压 19.7% / 血糖 15.8% / 舒张压 13.6% / 体重 11.7% / 心率 11.0% / 血氧 6.9%）与「异常人群占比 24.2%」满足 异常人群 < 各指标之和；平均响应时长、5 分钟达标率、满意度在驾驶舱与各专题页取同一口径。
- `src/api/mock/` 保留未删，随时可切回离线模式。

## 养老服务门户与身份

| 身份 | 账号 | 能做什么 |
| --- | --- | --- |
| 访客 | 无需登录 | 浏览找养老院/老年大学/养老保健品、提交养老咨询 |
| 个人账号 | `dispatch01` / `duty01` / `duty08` / `followup01` | 提交机构入驻申请、咨询与购买；被授权后进入对应的社区工作台模块 |
| 社区管理员 | `admin` / `platform` | 全部工作台模块 + 社区管理（入驻审核、账号授权、审计） |
| 养老机构账号 | 提交申请并通过审核后自动获得 | 在个人中心维护本机构资料 |

演示账号口令统一为 `ElderCare@2026`。

```bash
# 查看个人账号被授权的社区工作台模块
mysql -h127.0.0.1 -P3310 -uroot -p eldercare -e "SELECT u.username, GROUP_CONCAT(p.module) FROM sys_user u JOIN sys_account_permission p ON p.user_id=u.id GROUP BY u.id"
```

## 插画与图标流水线

```bash
node scripts/optimize-illustrations.mjs   # 抠图结果 → 裁切缩放 → 输出 WebP + PNG
```

- 源图由 AI 生成 1024×1024 PNG，再经内置图像处理技能 `buddy-image-processing` 的 `matting` 去背景。
- `scripts/.pyshim/requests.py` 是该技能在离线机器上的 `requests` 兼容层（pip 无法联网安装依赖）。
- 交付规格、适用页面与图标规范见 `docs/视觉规范-插画与图标.md`。

## 验收脚本

```bash
npm run dev            # 另开一个终端保持运行
node scripts/verify.mjs        # Mock 模式（无需登录）
node scripts/verify-login.mjs  # 真实后端模式：先用演示账号登录，再逐页截图与统计

# 档案卡片口径对账（需要数据库口令，脚本不保存凭据）
set -a && . ./server/db.env.local && set +a
DEMO_PASSWORD=你的演示账号口令 node scripts/reconcile-archive.mjs
```

`verify-login.mjs` 默认使用 `admin` 账号，可用环境变量覆盖：`U=followup01 P=你的口令 node scripts/verify-login.mjs`；它会额外打印每页被 403 拒绝的接口，便于核对岗位授权。

`reconcile-archive.mjs` 先执行 `server/db/reconcile-archive.sql` 拿到数据库全量口径，再逐个范围调用 `/elder/list`，比对「在册老人 / 独居老人 / 已绑定设备 / 多重慢病」四项，任意一项不一致即返回非零退出码，可直接接入流水线。

另外还有全角色验收脚本（接口层）：

```bash
node scripts/acceptance.mjs        # 需要后端已启动
```

按访客 / 三类个人账号 / 社区管理员 / 养老机构账号逐一核对接口可见性、越权拦截与八条关键业务流，当前 98/98 通过。

脚本用 puppeteer-core 驱动本机 Chrome，对六个页面依次执行：

1. 加载后统计面板 / KPI / 表格行 / 空图表数量，捕获 `console.error`、`pageerror`、`requestfailed`
2. 改变视口尺寸，验证**尺寸自适应**不产生新报错，且每个 canvas 的渲染尺寸与容器一致
3. 逐页输出全屏截图到 `.shots/`

最近一次记录结果：**六个页面通过（含缩放自适应），真实登录与按岗位授权正常，档案卡片与数据库对账 13 个范围全部一致**（2026-11-21）。

## 实现说明

- **按需引入 ECharts**：只注册用到的图表与组件（bar/line/pie/scatter/radar/heatmap/gauge/boxplot/funnel + grid/tooltip/legend/title/graphic/visualMap/markLine），并自定义 `care` 主题统一视觉。
- **响应式隔离**：`useChart` 中用 `toPlain()` 深拷贝剥离 Vue 响应式代理后再传给 ECharts，避免 ECharts 回写 option 触发 Vue watch 造成重复渲染。
- **视觉统一**：图标只有一套（`src/components/AppIcon.vue`），插画遵循 `docs/视觉规范-插画与图标.md`（只在登录主视觉、空态与完成态出现，数据面板不常驻插画）。
- **尺寸自适应**：`ResizeObserver` + `window.resize` 双通道监听，150ms 防抖合并高频事件。ECharts 5 的 `resize()` 内部在按需引入场景下偶发出现 `seriesModel.coordinateSystem` 未就绪（表现为 `Cannot read properties of undefined (reading 'type')`，热力图连带 `Heatmap must use with visualMap`），因此对 `resize()` 做了异常兜底：捕获后以 `notMerge` 方式重建模型（等价于首次挂载流程），仍失败则销毁重建实例，确保画布尺寸与图表内容始终正确。
- **视觉规范**：主色 `#3a6ff0`、辅色 `#12b0a4` / `#f2a63b` / `#e5544b`，风险等级与涨跌色遵循国内财务惯例（涨红跌绿），全部收敛在 `src/styles/variables.scss` 与 `src/utils/chartOptions.js`。
