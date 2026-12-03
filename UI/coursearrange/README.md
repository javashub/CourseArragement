# CourseArrange 前端 · coursearrange

基于遗传算法的课程排课系统的前端工程，位于仓库 `UI/coursearrange`。这是一个 Vue 3 单页应用，通过 `/api` 访问同仓库的 Spring Boot 后端；后端默认监听 `:8080`，前端开发服务器监听 `:8081`。

系统包含管理员（教务处）、教师、学生三类角色：管理员维护基础数据、组织架构、排课任务与系统配置，教师和学生查看个人课表与工作台。排课算法与数据库不在本工程范围内，参见仓库根目录 `README.md`。

## 技术栈

| 类别 | 依赖 | 版本 |
| --- | --- | --- |
| 框架 | Vue | ^3.5.13 |
| 构建 | Vite、@vitejs/plugin-vue | ^5.4.14 / ^5.2.1 |
| UI | Element Plus、@element-plus/icons-vue | ^2.9.7 / ^2.3.1 |
| 状态与路由 | Pinia、Vue Router | ^2.3.1 / ^4.5.0 |
| 网络 | Axios | ^1.8.4 |
| 代码规范 | ESLint 8、Prettier 3、eslint-plugin-vue | — |
| 测试 | Node 内置 `node:test` + `node:assert/strict` | — |

运行环境要求 **Node.js >= 18**（见 `package.json` 的 `engines`）。工程使用 ESM（`"type": "module"`）与 `<script setup>` 组合式 API，别名 `@` 指向 `src/`。

## 快速开始

### 1. 准备后端

前端所有业务接口都依赖后端，需先按仓库根目录 `README.md` 完成 MySQL 建库与增量脚本，并启动后端（默认 profile `dev`，端口 `:8080`）：

```bash
# 在仓库根目录执行
mvn -q -DskipTests compile
# 随后运行 CoursearrangeApplication
```

数据库连接可用 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` 覆盖。

### 2. 启动前端

```bash
cd UI/coursearrange
npm install
npm run dev
```

浏览器访问 <http://localhost:8081/#/login>。路由采用 hash 模式，因此地址中带 `#`。开发服务器绑定 `0.0.0.0`，局域网内可通过本机 IP 访问。

登录页支持「管理员 / 教师 / 学生」三种身份切换。为便于本地联调，`src/views/auth/LoginView.vue` 的 `DEFAULT_LOGIN_ACCOUNTS` 内置了三组演示账号，切换身份时会自动填充账号与密码（仍可手动修改）。这些账号必须存在于后端数据库中才能登录成功；**上线前应移除该常量中的明文凭据**。

## 可用脚本

| 命令 | 作用 |
| --- | --- |
| `npm run dev` | 启动 Vite 开发服务器（`:8081`），并把 `/api` 代理到后端 |
| `npm run build` | 生产构建，产物输出到 `dist/` |
| `npm run preview` | 本地预览 `dist/` 构建产物 |
| `npm run lint` | ESLint 检查 `.js` / `.vue` 文件 |
| `node --test` | 运行 `src/` 下全部 `*.test.js`（工程未提供 `npm test` 脚本） |

当前验证基线：`node --test` 共 48 个用例全部通过；`npm run lint` 退出码为 0，存在若干 `vue/attributes-order` 告警（0 error）；`npm run build` 构建成功，因打包体积较大会有 chunk 超过 500 kB 的提示，不影响产物生成。

## 环境变量

配置文件为 `.env.development` 与 `.env.production`，均由 Vite 按模式加载。

| 变量 | 开发环境 | 生产环境 | 说明 |
| --- | --- | --- | --- |
| `VITE_APP_TITLE` | `课程排课系统-开发环境` | `课程排课系统` | 用于页面标题后缀 |
| `VITE_API_BASE_URL` | `/api` | `/api` | Axios `baseURL`，相对路径 |
| `VITE_API_PROXY_TARGET` | `http://127.0.0.1:8080` | 未设置 | 仅开发服务器代理目标 |

关于 `VITE_API_PROXY_TARGET`：`vite.config.js` 通过 `process.env` 读取该值，因此**覆盖时必须作为 shell 环境变量传入**，仅修改 `.env.development` 不会改变代理目标：

```bash
VITE_API_PROXY_TARGET=http://192.168.1.10:8080 npm run dev
```

未显式设置时，代理目标默认为 `http://127.0.0.1:8080`。

## 目录结构

```
UI/coursearrange/
├── index.html                 # 入口 HTML，含首屏主题防闪烁脚本
├── vite.config.js             # 别名 @、开发服务器与 /api 代理
├── .env.development / .env.production
└── src/
    ├── main.js                # 应用装配：Pinia、Router、Element Plus、全局样式
    ├── App.vue                # 仅承载 <router-view />
    ├── api/
    │   ├── request.js         # Axios 实例与请求/响应拦截器
    │   └── modules/           # 按业务域拆分的接口：auth / base / course / system / rbac / dashboard
    ├── router/
    │   ├── index.js           # 路由表与全局前置守卫
    │   └── accessGuard.js     # 权限重定向的纯函数
    ├── stores/
    │   ├── auth.js            # 登录态、权限码、菜单
    │   └── app.js             # 应用标题与主题
    ├── layouts/               # BasicLayout 外壳、TopNav 顶栏、TabBar 页签与导航工具函数
    ├── components/            # PageHeader、AccountMenu、ThemeSwitcher 等复用组件
    ├── views/                 # 页面级组件，按业务域分目录
    │   ├── auth/ dashboard/ base/ organization/
    │   ├── course/            # 排课任务、课表与课表网格工具
    │   ├── system/            # 系统配置、RBAC、重构说明
    │   ├── teacher/ student/  # 教师 / 学生工作台与课表
    │   └── account/           # 个人中心
    ├── styles/index.css       # 唯一的设计 token 源与 Element Plus 全局覆写
    ├── utils/                 # storage.js、http.js 等工具
    └── constants/storage.js   # 本地存储键名
```

`*.test.js` 与被测的纯函数模块同目录放置，便于就地验证。

## 主要页面

路由定义在 `src/router/index.js`，全部挂在 `BasicLayout` 下（`/login` 除外）。

| 模块 | 路径 | 权限码示例 |
| --- | --- | --- |
| 登录 | `/login` | 公开 |
| 工作台 | `/dashboard` | `page:dashboard:view` |
| 排课任务 / 课表管理 | `/course-plan`、`/schedule` | `page:course-plan:view`、`page:schedule:view` |
| 基础数据 | `/base-data/teachers`、`/students`、`/courses`、`/classrooms` | `page:teacher:view` 等，复用 `BaseDataView` 并按 `meta.resourceTab` 切换 |
| 组织架构 | `/organization/campus`、`/college`、`/stage`、`/region` | `page:campus:view` 等 |
| 系统配置 / 权限管理 | `/system/config`、`/system/rbac` | `page:config:view`、`page:rbac:view` |
| 教师 / 学生端 | `/teacher/*`、`/student/*` | `page:teacher-*:view`、`page:student-*:view` |
| 个人中心 / 说明 | `/profile`、`/guide` | 无需权限码 |

## 关键开发约定

以下约定属于本工程的硬约束，详细规则见同目录的 `AGENTS.md`。

### 请求层

- 所有接口必须经 `src/api/request.js` 与 `src/api/modules/*.js` 暴露，**页面和 Store 中禁止直接使用裸 `axios`**。
- 响应拦截器直接返回后端响应体，调用方从 `data` 取业务数据；`code !== 0` 时统一弹错并 reject，需要自行处理错误时传 `{ meta: { silentError: true } }`。
- 请求拦截器自动注入 Sa-Token 凭证，请求头字段为 **`satoken`**；超时 15 秒。
- 分页参数统一 `pageNum` / `pageSize`；拦截器会把 `pageSize` 与 `limit` 限制在 1–100。
- 401 或业务登录失效会被统一处理：清除认证相关本地存储、提示、延迟 1 秒后整页跳回登录页，并保留原跳转地址。

### 鉴权与路由

- 登录态、权限码、菜单由 `stores/auth.js` 管理，本地存储统一走 `utils/storage.js`。
- 全局守卫顺序：`meta.public` 放行 → 未登录跳 `/login?redirect=...` → 首次访问调用 `authStore.loadAuthContext()` 拉取 `/auth/context` → 用 `meta.permission` 校验 → 无权限时跳转到 `firstAccessiblePath`。
- 侧栏/顶栏菜单由后端返回的 `menus` 驱动，其 `routePath` 必须与前端路由注册的路径一致，否则会提示「菜单路由未注册」。新增页面需补齐 `meta.title`，需要控权时补 `meta.permission`。
- 不要绕过 `loadAuthContext()` 另写一套权限初始化逻辑。

### 主题与样式

- 主题通过 `<html data-theme>` 切换，可选值：`daylight`（默认）、`deep-teal`、`top-nav`、`graphite`、`emerald`。主题同时决定色板与导航布局（仅 `top-nav` 使用顶栏，其余为侧栏）。
- `index.html` 的内联脚本在样式生效前恢复缓存主题，避免刷新闪烁；登录成功后由 `user.uiTheme` 覆盖本地值，切换结果通过 `/auth/ui-theme` 持久化到账号。
- `src/styles/index.css` 是唯一的设计 token 源；列表页统一使用 `PageHeader`，组件内不写主题判断分支，靠 CSS 变量自动跟随。
- `views/course/ScheduleView.vue` 的课表网格与 12 色板样式处于冻结状态，改动前务必阅读 `AGENTS.md`。

## 验证

提交前建议至少执行受影响侧的最小验证：

```bash
npm run lint        # 静态检查
node --test         # 纯函数 / 路由工具 / 文案常量等轻量测试
npm run build       # 涉及构建风险时执行
```

新增纯逻辑模块时，优先补同目录的 `*.test.js`，使用 `node:test` + `node:assert/strict`。

## 生产构建与部署

```bash
npm run build
```

产物为静态文件 `dist/`，可托管在 Nginx 等静态服务器上。部署时需注意两点：

1. **必须配置 `/api` 反向代理**。`VITE_API_BASE_URL` 是相对路径 `/api`，且后端 Controller 的映射路径本身即以 `/api` 开头（无 `context-path`），因此代理必须**保留 `/api` 前缀**，不能 rewrite 去掉：

   ```nginx
   location /api/ {
       proxy_pass http://127.0.0.1:8080;   # 末尾不带 /，保留原始路径
       proxy_set_header Host $host;
       proxy_set_header X-Real-IP $remote_addr;
   }
   ```

2. **hash 路由无需 history fallback**，静态服务器不需要把所有路径回退到 `index.html`。Vite 默认 `base` 为 `/`；若部署到子路径，需在 `vite.config.js` 中调整 `base` 后重新构建。

## 常见问题

| 现象 | 排查方向 |
| --- | --- |
| 登录或页面数据请求 404 / 网络异常 | 后端是否启动在 `:8080`；`VITE_API_PROXY_TARGET` 是否正确；生产环境 `/api` 反代是否配置 |
| 路由跳转后立刻回到登录页 | 凭证是否过期；`/auth/context` 是否返回 401；`satoken` 请求头是否被网关注销 |
| 菜单点击提示「菜单路由未注册」 | 后端 `routePath` 与 `src/router/index.js` 中注册的路径不一致 |
| 页面可见但无权限、被重定向 | 目标路由的 `meta.permission` 与账号权限码不匹配 |
| 刷新后主题闪一下 | 检查 `index.html` 内联脚本与 `course-arrange-ui-theme` 缓存值是否合法 |
| 演示账号登录失败 | 后端是否完成建库与初始化数据；`DEFAULT_LOGIN_ACCOUNTS` 中的账号是否存在于用户表 |

## 相关文档

- 仓库根目录 `README.md`：系统整体架构、数据库初始化、后端启动
- 仓库根目录 `AGENTS.md`：仓库级事实与硬约束
- 本目录 `AGENTS.md`：前端编码、API、Store、路由、UI 与样式规范（开发约定以该文件及源码为准）
- 仓库根目录 `doc/`、`docs/plans/`：数据库设计、增量 SQL 与阶段实施计划
