# 项目结构与说明

## 概览
- 前端：`Vue 3 + Vite + TypeScript + Element Plus + Pinia`
- 后端：`Spring Boot`（位于 `backend/` 目录），REST API 提供分区、设备、传感器、物种等资源
- 测试与工具：`Playwright` 端到端测试、`ESLint` 代码质量、`vue-tsc` 类型检查

## 根目录
- `package.json`：项目脚本与依赖
  - `dev`：启动前端开发服务器（`vite`）
  - `build`：类型检查并构建前端
  - `preview`：本地预览构建产物
  - `test:e2e`：运行 Playwright 测试
  - `lint`：运行 ESLint 并自动修复
- `vite.config.ts`：Vite 配置
- `README.md`：项目简要说明
- `index.html`：前端入口模板
- `playwright.config.ts`：E2E 测试配置
- `tsconfig*.json`：TypeScript 配置（应用、Node、根）
- `.vscode/`：编辑器扩展建议
- `public/`：静态资源（如 `favicon.ico`）
- `e2e/`：端到端测试用例（`vue.spec.ts`）
- `docs/`：项目文档（本文件）

## 前端结构（`src/`）
- `main.ts`：应用入口，注册路由与状态管理
- `App.vue`：顶层应用组件
- `layout/MainLayout.vue`：主布局（顶部导航、主体区域等）
- `router/index.ts`：路由配置
  - `'/home'`：首页视图
  - `'/spider'`、`'/flower'`、`'/honey'`：三大分区视图
  - `'/monitor'`：监控视图（分区数据聚合）
  - `'/spider/:id'`、`'/flower/:id'`、`'/honey/:id'`：分区详情复用同一详情组件
  - `'/login'`、`'/register'`：认证视图
  - `'/admin'`：管理员面板（需要管理员权限）
- `stores/`
  - `auth.ts`：认证状态（`token`、`isAdmin`）、路由守卫配合使用
  - `counter.ts`：示例/占位状态模块
- `api/client.ts`：前端 API 客户端
  - `API_BASE = 'http://localhost:8081'`
  - `request()`：统一请求封装，自动附加 `Authorization`
  - 防空响应解析：避免对 `DELETE` 无内容响应做 `json()` 导致异常
  - 主要资源与类型：
    - `Zone`、`ZoneDevice`、`ZoneSensor`
    - `Species`（物种）、`SpeciesHint`（环境提示）
    - 设备 CRUD（`createDevice`、`updateDevice`、`deleteDevice`）
    - 管理端数据（`/admin/users`、`/admin/devices`、`/admin/sensors`）
- `views/`：页面视图
  - `HomeView.vue`：首页
  - `SpiderView.vue`、`FlowerView.vue`、`HoneyView.vue`：对应分区的区块/物种展示与操作
  - `SpiderDetail.vue`：分区详情页（路由复用）
  - `MonitorView.vue`：监控大盘（平均值、趋势等）
  - `LoginView.vue`、`RegisterView.vue`：认证
  - `AdminView.vue`：管理员面板（用户与设备管理；设备创建对话框）

## 后端结构（`backend/`）
- `pom.xml`：Maven 配置（Spring Boot 插件）
- `mvnw/mvnw.cmd`：Maven Wrapper（无需全局安装 Maven）
- `src/main/java/com/greenhouse/`
  - `controller/`：REST 控制器
    - `ZoneController`：分区相关接口（如 `GET /zones`、`GET /zones/{zoneId}/devices`）
    - `DeviceController`：设备 CRUD（`POST /zones/{zoneId}/devices`、`PUT /devices/{deviceId}`、`DELETE /devices/{deviceId}`）
    - `AdminController`：管理员接口（列表用户、设备、传感器；权限校验）
  - `model/`：实体模型（`Device`、`Sensor`、`Zone`、`User`）
  - `repository/`：数据访问（JPA Repository）
    - `DeviceRepository`、`SensorRepository`、`ZoneRepository` 等
  - `service/`：服务层（如 `MetricsService` 提供最新/聚合指标）
- `uploads/`：物种图片上传目录（静态资源）

## 数据与视图关系
- 分区（`Zone`）—设备（`Device`）—传感器（`Sensor`）—物种（`Species`）
  - 前端三个分区视图根据分区名称（蜘蛛/花卉/蜂房）加载对应区块设备与物种
  - `SpeciesHint` 将实时或最新环境数据与物种阈值关联，给出提示

## 运行与调试
- 开发（前端）：
  - `npm run dev` → `http://localhost:5173/`
  - 管理员路由需登录并具有管理员权限（`stores/auth.ts`）
- 预览构建：
  - `npm run build && npm run preview`
- 后端启动：
  - 进入 `backend/` → 运行 `./mvnw.cmd spring-boot:run`
  - 默认 API 基础地址：`http://localhost:8081`

## 测试与质量
- `npm run test:e2e`：运行 Playwright 测试（`e2e/vue.spec.ts`）
- `npm run type-check`：TypeScript 构建级类型检查（`vue-tsc`）
- `npm run lint`：ESLint 检查与修复（含 `eslint-plugin-vue`、`eslint-plugin-playwright`）

## 代码风格与约定
- 前后端均采用清晰、最小改动原则；避免不相关修改
- API 客户端统一错误处理并在视图中以 `ElMessage` 反馈
- 路由守卫在前端根据 `token` 与 `isAdmin` 控制访问

## 常见问题
- 删除设备返回无内容导致前端解析异常：已在 `request()` 中做空响应处理
- 分区状态显示：可由后端依据最近传感器时间戳计算或前端视图进行展示策略调整

## 目录速览（简化）
```
.
├── backend/                 # Spring Boot 后端
├── src/                     # 前端源码
│  ├── api/                  # API 客户端与类型
│  ├── layout/               # 布局组件
│  ├── router/               # 路由
│  ├── stores/               # 状态管理
│  └── views/                # 页面视图
├── e2e/                     # 端到端测试
├── public/                  # 静态资源
├── docs/                    # 文档
├── package.json             # 脚本与依赖
└── vite.config.ts           # Vite 配置
```