# 项目开发规范与协作指南

> 本文件是 17 组“再生资源回收智能识别与行情计价”项目的统一协作说明，供项目经理、开发成员和各自使用的 AI 工具共同阅读。
>
> 规范优先级：`rules.md`（唯一强制开发规范）> `docs/architecture.md` / `docs/pr-checklist.md` / `deploy.md` > 本指南。  
> 本指南只做汇总和操作说明，不替代经理提供的 `documents` 模板文档。配置完成后按同目录 `VERIFY.md` 逐项检验。

## 1. 项目根目录与仓库

- 项目根目录：`D:\实训项目\project17`
- GitHub 仓库：`https://github.com/ltttt09/Recycle.git`
- 当前分支策略按经理模板执行：
  - `master`：发布分支，受保护，禁止直接推送和强推
  - `develop`：集成分支，功能开发完成后先合入这里
  - `feature/<模块>-<简述>`：功能分支
  - `fix/<模块>-<简述>`：普通修复分支
  - `hotfix/<简述>`：紧急修复，从 `master` 拉出，修复后同时合回 `master` 和 `develop`
- 提交格式：`type(scope): 描述`，`type` 使用 `feat / fix / refactor / docs / chore / test`
- 所有合并通过 Pull Request，至少 1 名非作者 Review，并按 `docs/pr-checklist.md` 逐项检查。
- 自动检查：`.github/workflows/verify.yml` 会在 PR 和推送到 `develop`/`master` 时运行 `backend`、`frontend`、`ai` 三个检查；合并前要求这三个检查通过。
- 禁止提交密码、密钥、真实用户数据、`node_modules`、`target`、`.venv`、`dist`、日志和本地 `.env`。

> 说明：GitHub 默认分支已切到 `master`，日常开发从 `develop` 拉功能分支。分支保护只限制直接 push `master`/`develop`，组员可以正常 push `feature/*` 分支后发起 PR；PR 阶段用 CI（后端构建、前端构建、AI pytest）、AI 检查和 B/C 交叉 Review 检查，项目经理按 `VERIFY.md` 和 `docs/pr-checklist.md` 核对结果和证据，不必逐行读代码。

## 2. 目录结构

```text
project17/
├── AGENTS.md                  # 本协作指南
├── README.md                  # 项目说明（经理模板）
├── rules.md                   # 开发规范（经理模板，唯一强制规范）
├── deploy.md                  # 部署文档（经理模板）
├── .editorconfig              # 代码格式配置（经理模板）
├── docs/
│   ├── architecture.md        # 架构总览（经理模板）
│   ├── pr-checklist.md        # PR 检查清单（经理模板）
│   └── adr/
│       ├── 0001-snowflake-id.md
│       ├── 0002-x-file-storage.md
│       └── 0003-cache-consistency.md
├── backend/                   # RuoYi-Vue 3.9.3 多模块后端
├── frontend/                  # RuoYi-Vue3 3.9.3 管理端
├── miniprogram/               # 微信小程序原生端
└── ai/                        # Python FastAPI AI 服务
```

说明：`D:\实训项目\docs\`、`D:\实训项目\scripts\`、`D:\实训项目\tests\`、`D:\实训项目\deploy\` 是外层内部工作资料，不在 `project17` 仓库内；`project17` 只保留经理要求放入的项目和规则文档。

## 3. 后端结构与强制约定

后端位于 `backend/`，基于 RuoYi-Vue 3.9.3，现有模块：

- `ruoyi-admin`：Web 启动入口
- `ruoyi-common`：公共工具、`BaseDO`、`R`、`BizException`、`IErrorCode`
- `ruoyi-framework`：安全、JWT、异常处理、框架配置
- `ruoyi-system`、`ruoyi-quartz`、`ruoyi-generator`：若依基础模块，只做维护和缺陷修复，不植入业务
- `ruoyi-auth`：统一认证模块
- `ruoyi-business`：当前业务模块，新增业务放这里

### 3.1 新业务规则

1. 新业务一律放 `ruoyi-business`，不直接改若依原有模块；后续如拆独立业务模块，按 `ruoyi-*` 命名并在根 `pom.xml` 注册。
2. Controller 按端分包：
   - `com.ruoyi.business.controller.app`：用户端/小程序端接口，前缀 `/app/v1/**`
   - `com.ruoyi.business.controller.pc`：管理端接口，管理后台沿用若依规则
3. 业务实体必须：
   - 继承 `com.ruoyi.common.core.domain.BaseDO`
   - 类上加 `@TableName("re_xxx")`
   - 表名统一 `re_` 前缀，小写下划线，例如 `re_batch`、`re_batch_image`
   - 公共字段由 `BaseDO` 提供：`id`、`creator`、`create_time`、`updater`、`update_time`、`deleted`
   - 主键使用雪花算法，插入时自动填充，业务代码不要手工赋值
   - 逻辑删除字段为 `deleted`，`0` 未删除、`1` 已删除，由 MyBatis-Plus 逻辑删除处理
4. 接口规范：
   - 统一返回 `R<T>`；分页列表返回 `TableDataInfo`
   - 入参用 DTO，出参用 VO，禁止直接透传 DO
   - 业务异常抛 `BizException`，不要裸抛 `RuntimeException`
   - Controller 加 `@Tag`、`@Operation`，DTO/VO 字段加 `@Schema(description = "...")`
   - 用户端接口统一 `/app/v1/**`，商户/其他端按模板使用版本前缀
5. 错误码从 `10000` 起分段，避开 HTTP 状态码，同一含义全系统唯一。
6. 权限：
   - 后端使用 `@PreAuthorize("@ss.hasPermi('...')")`
   - 前端按钮权限使用 `v-hasPermi`
   - 权限字符、菜单 `perms`、后端注解三处保持一致
   - 权限字符业务前缀由团队按模块确定，避免各写一套
7. 数据库：
   - 库、表、字段统一 `utf8mb4` / `utf8mb4_general_ci`
   - 金额用 `decimal(10,2)` + `BigDecimal`，禁止 `double/float`
   - 时间用 `datetime`，Java 侧统一 `Date`，格式 `yyyy-MM-dd HH:mm:ss`
   - 状态/类型字段使用 `sys_dict` 数据字典，`dict_type` 使用 `re_` 前缀
   - 分页 `pageSize` 上限 100；批量写单批不超过 500
8. 数据库变更：
   - 业务表结构通过 Flyway 管理，迁移脚本放 `backend/ruoyi-admin/src/main/resources/db/migration/`
   - 命名 `V<版本>__<说明>.sql`，例如 `V2__create_re_batch.sql`
   - 禁止修改已发布的迁移脚本；修改用新版本脚本
   - 若依基线脚本仍在 `backend/sql/`，不纳入 Flyway
9. 缓存与幂等：
   - 缓存统一“先写数据库，成功后删除缓存”
   - Redis Key 统一小写冒号分层并设置 TTL
   - 写接口按需加 `@RepeatSubmit`，跨实例互斥用 Redis 锁并放事务外
10. 事务：
    - 新业务用 `@Transactional(rollbackFor = Exception.class)`
    - 事务内禁止远程调用、长耗时 IO、线程池异步提交

### 3.2 认证与接口入口

- 统一认证模块：`ruoyi-auth`
- 登录接口：`POST /auth/v1/login`
- 请求体：`{ "username": "...", "password": "...", "code": "...", "uuid": "..." }`
- 返回：`R<Map>`，token 在 `data.token`
- 前端请求封装已按此调整；其他端接入统一认证 token。
- 健康检查：`GET /app/v1/health`

## 4. 前端与小程序约定

### 4.1 管理端 frontend

- 技术栈：Vue 3 + Vite + Element Plus + TypeScript
- 新业务按业务域放在：
  - `src/views/<业务域>/`
  - `src/api/<业务域>/`
  - `src/types/<业务域>/`
- 页面入口 `index.vue`，私有组件放页面 `components/`
- 路由优先由后台菜单动态生成，组件路径 `views/<业务域>/<功能>/index`
- 所有请求统一走 `src/utils/request.ts`，页面不直接调用 axios，不拼接 `VITE_APP_BASE_API`
- 按钮权限用 `v-hasPermi` / `checkPermi`
- 样式使用 `scoped`，不覆盖全局样式
- 不把新业务塞进 `views/system`、`api/system`

### 4.2 小程序 miniprogram

- 微信小程序原生，不使用 RuoYi-App 或第三方框架
- 接口请求统一封装在 `utils/request.js`，页面不直接调用 `wx.request`
- 后端地址配置在 `miniprogram/utils/config.js` 的 `BASE_URL`
- 页面按业务域分目录，权限与后端接口保持一致

## 5. 当前代码实现状态（截至 2026-12-30）

### 已实现

- `BaseDO`：雪花主键、`creator/create_time/updater/update_time/deleted`
- `DataFillInterceptor`：公共字段自动填充，无登录上下文时填 `system`
- `MybatisPlusConfig`：雪花主键策略、逻辑删除字段 `deleted`、删除值 1 / 未删除值 0
- `R<T>`、`TableDataInfo`、`BizException`、`IErrorCode`
- `GlobalExceptionHandler` 已处理 `BizException`，返回 `R.fail(code, msg)`
- `ruoyi-auth` Maven 模块，登录接口 `/auth/v1/login`
- 前端登录 API 和 token 读取已切到统一认证返回结构
- `ruoyi-business` 健康检查已移到 `controller.app`，路径 `/app/v1/health`，返回 `R<String>`
- Flyway 依赖、配置和 `V1__baseline.sql` 已加入
- x-file-storage 依赖、`@EnableFileStorage`、本地存储配置已加入
- 根目录规则文档已按经理模板恢复并替换项目占位符，表前缀统一 `re_`

### 尚未完全实现，开发时不要误以为已有

- `ruoyi-auth` 目前只有账号密码登录，验证码、注册、第三方登录尚未迁入
- x-file-storage 只完成依赖和本地平台配置，后台“存储配置”表和管理页面尚未实现
- Docker 部署脚本 `bin/docker-up.sh`、`bin/local-up.sh` 和 Docker Compose 尚未创建；`deploy.md` 中这些是模板要求，落地时需补齐
- 多租户按模板属于“可选能力”，当前未启用；如要启用需补 `TenantDO`、租户拦截器和租户上下文
- 若依原有系统管理接口仍使用 `AjaxResult` / `ServiceException`，若依原有系统表实体仍继承 `BaseEntity`；新业务代码必须使用 `BaseDO`、`R<T>`、`BizException`
- 业务表、业务实体、业务 Controller/Service/Mapper 尚未开始创建；Flyway 目前只有基线 `V1__baseline.sql`
- 模板中的 `DataRuleInterceptor` / `TenantTaskDecorator` 等类名目前未单独建立；逻辑删除由 MyBatis-Plus 全局配置实现

## 6. 本地环境与启动

### 6.1 环境版本

- JDK 17+（本机示例：`D:\jdk`）
- Maven 3.9+（本机示例：`D:\apache-maven-3.6.3\apache-maven-3.6.3`）
- Node.js 22+、pnpm 10+
- Python 3.13+（AI 服务使用 `ai/.venv`）
- MySQL 8.0（数据库名 `ry-vue`，本机服务名 `MySQL80`）
- Redis 5+（本机示例：`C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100`）
- 端口：后端 `8080`、前端 `80`、AI `8000`、MySQL `3306`、Redis `6379`

### 6.2 环境变量

- `MYSQL_ROOT_PASSWORD`：MySQL root 密码，只通过环境变量提供，不写入仓库
- `JAVA_HOME`：JDK 路径
- `token.secret`：JWT 密钥，仓库中只是上游默认值，部署前必须替换为强密钥，不写入文档

### 6.3 启动顺序

1. 启动 MySQL 服务（需要管理员权限）：
   ```powershell
   Start-Service MySQL80
   ```
2. 启动 Redis：
   ```powershell
   cd "C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100"
   .\redis-server.exe redis.windows.conf
   ```
   验证：`redis-cli ping` 返回 `PONG`。
3. 初始化数据库（首次）：
   - 使用 `--default-character-set=utf8mb4` 导入 `backend/sql/` 下的若依基线脚本到 `ry-vue`
   - 启动后端后 Flyway 自动执行 `backend/ruoyi-admin/src/main/resources/db/migration/` 下迁移
4. 启动后端：
   ```powershell
   cd "D:\实训项目\project17\backend"
   $env:JAVA_HOME = "D:\jdk"
   & "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
   java -jar ruoyi-admin\target\ruoyi-admin.jar
   ```
   验证：`GET http://localhost:8080/app/v1/health` 返回 `ruoyi-business ok`。
5. 启动管理端：
   ```powershell
   cd "D:\实训项目\project17\frontend"
   pnpm install
   pnpm dev
   ```
6. 启动 AI 服务：
   ```powershell
   cd "D:\实训项目\project17\ai"
   .\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
   ```
   验证：`GET http://localhost:8000/health` 返回 `{"status":"ok","service":"recycle-ai"}`。
7. 小程序：用微信开发者工具导入 `D:\实训项目\project17\miniprogram`，修改 `miniprogram/utils/config.js` 的 `BASE_URL`。

### 6.4 构建与测试命令

```powershell
# 后端构建
cd "D:\实训项目\project17\backend"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests

# 前端构建
cd "D:\实训项目\project17\frontend"
pnpm build:prod

# AI 测试
cd "D:\实训项目\project17\ai"
.\.venv\Scripts\python.exe -m pytest -q
```

## 7. 给组员 AI 的一步启动提示词

直接把下面这一整段发给组员的 AI 即可，包含拉取代码、切换分支、阅读规范、检查环境和汇报结果：

```text
请直接执行以下启动操作：
1. 如果还没有项目，先执行 git clone -b develop https://github.com/ltttt09/Recycle.git 并进入项目根目录；如果已有项目，先执行 git checkout develop 再执行 git pull 拉取最新代码。
2. 阅读根目录 AGENTS.md、VERIFY.md、README.md、rules.md、deploy.md，以及 docs/architecture.md、docs/pr-checklist.md、docs/adr/ 下所有文件。
3. 按 VERIFY.md 检查本地环境：JDK、Maven、Node/pnpm、Python、MySQL、Redis；启动 Redis、后端、前端和 AI 服务，逐项执行 VERIFY.md 的检验命令。
4. 不要先修改业务代码，先汇报：当前分支、环境检查结果、VERIFY.md 哪些通过、哪些未通过、阻塞原因。
5. 后续修改必须严格遵守 rules.md：新业务使用 BaseDO、雪花 ID、deleted 逻辑删除、R<T>、BizException、Flyway 迁移和 re_ 表前缀；用户端接口使用 /app/v1/**，管理端沿用若依规则；开始修改前先说明改动范围和影响，完成后重新运行构建和 VERIFY.md 检查。
```

## 8. 修改代码前后的检查清单

- [ ] 已阅读 `rules.md`、`docs/architecture.md`、`docs/pr-checklist.md`
- [ ] 新业务放在 `ruoyi-business`，没有直接改若依原有模块
- [ ] 实体继承 `BaseDO`，有 `@TableName("re_xxx")`，表前缀 `re_`
- [ ] 主键雪花 ID，公共字段由自动填充处理，逻辑删除用 `deleted`
- [ ] 接口返回 `R<T>` / `TableDataInfo`，业务异常用 `BizException`
- [ ] 用户端接口 `/app/v1/**`，Controller 放在 `controller.app` 或 `controller.pc`
- [ ] 新表变更通过 Flyway 新脚本提交，未改已发布脚本
- [ ] 前端请求统一走 `request.ts`，按钮权限与后端一致
- [ ] 没有提交密钥、密码、真实用户数据、依赖目录和构建产物
- [ ] 已运行后端构建、前端构建和相关测试
- [ ] 已按 `VERIFY.md` 检查文档合规、代码结构和运行环境

## 9. 当前验证记录

- 后端：`mvn -pl ruoyi-admin -am package -DskipTests` 构建成功（9 个模块）
- 后端启动：日志出现 `Started RuoYiApplication`，`GET http://localhost:8080/app/v1/health` 返回 `{"code":200,"data":"ruoyi-business ok","msg":"操作成功"}`
- 统一认证：`POST /auth/v1/login` 已生效，空请求返回验证码已失效，不是 404
- 前端：`pnpm build:prod` 构建成功；本地 `pnpm dev` 启动后 `http://127.0.0.1:80/` 返回 HTTP 200；`/dev-api/app/v1/health` 代理返回正常
- AI：`.venv\Scripts\python.exe -m pytest -q` 通过（1 passed）；`GET http://127.0.0.1:8000/health` 返回 `{"status":"ok","service":"recycle-ai"}`
- Redis：本地启动后 `redis-cli ping` 返回 `PONG`
- MySQL：`MySQL80` 服务运行中，版本 8.0.42，数据库 `ry-vue` 存在
- Flyway：`flyway_schema_history` 已创建，存在 `BASELINE` 记录且 `success=1`
- x-file-storage：启动日志显示加载 `local-plus-1` 本地存储平台；日志提示未实现 `FileRecorder`，文件上传之外的部分功能暂不可用

## 10. 与经理模板的合规核对

已完成核对：

- `.editorconfig`、`rules.md`、`docs/architecture.md`、`docs/pr-checklist.md`、`docs/adr/0001~0003` 与经理模板原文一致，仅替换了项目占位符
- `deploy.md` 与模板一致，仅修正模板中 `ruoyi-admin.jar.jar` 的重复后缀
- `README.md` 与模板一致，额外补充了 `ai/` 目录说明和“当前已建立业务模块为 `ruoyi-business`”一句
- 已移除主题、暗黑模式、多语言相关要求
- 表前缀和字典前缀已统一为 `re_`
- 代码侧已补齐 `BaseDO`、雪花 ID、`deleted` 逻辑删除、自动填充、`R<T>`、`BizException`、`ruoyi-auth`、Flyway、x-file-storage、`/app/v1/**` 等核心基础设施
- 第 5 节列出的未完成项仍属于后续开发任务，组员开始写业务前需要先按模板补齐或确认
