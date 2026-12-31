# 项目规范与环境检验文档

> 用途：组员完成本地配置或 AI 修改代码后，按本文件逐项检查，确认项目结构、规范、环境和 Git 状态没有跑偏。
>
> 检验原则：能实际执行的就执行命令并记录输出；不能执行的写“未验证”和原因，不要口头声称通过。

## 1. 检验前准备

在仓库根目录执行；仓库文件夹名建议为 `project17`（本机示例 `D:\实训项目\project17`，组员设备上的路径可以不同）。以下命令默认当前目录就是项目根目录：

需要确认的服务：

- MySQL 8.0（服务名 `MySQL80`，端口 3306，数据库 `ry-vue`）
- Redis（端口 6379）
- 后端（端口 8080）
- 前端（端口 80）
- AI 服务（端口 8000）

## 2. 规则文档合规检验

### 2.1 必查文件是否存在

```powershell
cd "D:\实训项目\project17"
$files = @(
  "AGENTS.md", "VERIFY.md", "README.md", "rules.md", "deploy.md", ".editorconfig",
  "docs\architecture.md", "docs\pr-checklist.md",
  "docs\adr\0001-snowflake-id.md",
  "docs\adr\0002-x-file-storage.md",
  "docs\adr\0003-cache-consistency.md"
)
$files | ForEach-Object {
  if (Test-Path $_) { "[OK] $_" } else { "[MISSING] $_" }
}
```

预期：全部 `[OK]`。

### 2.2 经理模板关键条款是否存在

在 `rules.md` 中确认以下关键词和规则仍然存在，不能被简化或删除：

- [ ] 实体继承 `BaseDO`
- [ ] 主键统一使用雪花算法
- [ ] 公共字段自动填充：`creator/create_time/updater/update_time/deleted`
- [ ] 逻辑删除字段 `deleted`，默认 0，删除值 1
- [ ] 统一返回 `R<T>`，分页 `TableDataInfo`
- [ ] 业务异常 `BizException` / `IErrorCode`
- [ ] 用户端接口 `/app/v1/**`，商户端 `/merchant/v1/**`
- [ ] 独立认证模块 `ruoyi-auth`
- [ ] 数据库变更使用 Flyway
- [ ] 文件存储使用 x-file-storage
- [ ] 分支使用 `master` + `develop`
- [ ] 表前缀 `re_`
- [ ] 多租户保留为“可选能力，按项目取舍”
- [ ] 不包含主题、暗黑模式、多语言 `zh-CN` / `en-US` 要求

快速检查命令：

```powershell
cd "D:\实训项目\project17"
Select-String -Path rules.md -Pattern "BaseDO|雪花算法|deleted|R<T>|BizException|/app/v1|ruoyi-auth|Flyway|x-file-storage|master|develop|re_|多租户"
Select-String -Path rules.md,README.md,deploy.md,docs\architecture.md,docs\pr-checklist.md -Pattern "主题|暗黑|多语言|i18n|zh-CN|en-US"
```

预期：

- 第一条能搜到上述全部关键条款
- 第二条没有输出

### 2.3 模板占位符检查

```powershell
cd "D:\实训项目\project17"
Select-String -Path README.md,rules.md,deploy.md,docs\architecture.md,docs\pr-checklist.md,docs\adr\*.md -Pattern "\{\{|\}\}"
```

预期：没有输出，不能残留 `{{项目名}}`、`{{MODULE_PREFIX}}` 等占位符。

## 3. 代码结构与规范检验

### 3.1 后端模块

```powershell
cd "D:\实训项目\project17\backend"
Get-ChildItem -Directory | Select-Object -ExpandProperty Name
```

预期包含：

```text
ruoyi-admin
ruoyi-auth
ruoyi-business
ruoyi-common
ruoyi-framework
ruoyi-generator
ruoyi-quartz
ruoyi-system
```

### 3.2 基础规范代码

确认以下文件存在：

```text
backend/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/BaseDO.java
backend/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/R.java
backend/ruoyi-common/src/main/java/com/ruoyi/common/exception/BizException.java
backend/ruoyi-common/src/main/java/com/ruoyi/common/exception/IErrorCode.java
backend/ruoyi-business/src/main/java/com/ruoyi/business/config/DataFillInterceptor.java
backend/ruoyi-business/src/main/java/com/ruoyi/business/config/MybatisPlusConfig.java
backend/ruoyi-auth/src/main/java/com/ruoyi/auth/controller/AuthController.java
backend/ruoyi-admin/src/main/resources/db/migration/V1__baseline.sql
```

检查要点：

- [ ] `BaseDO` 包含 `id`、`creator`、`createTime`、`updater`、`updateTime`、`deleted`
- [ ] `BaseDO.id` 使用 `IdType.ASSIGN_ID`（雪花）
- [ ] `BaseDO.deleted` 使用 `@TableLogic`，0 未删除、1 已删除
- [ ] `DataFillInterceptor` 自动填充公共字段，无登录上下文时填 `system`
- [ ] `MybatisPlusConfig` 配置 `logicDeleteField = deleted`、删除值 `1`、未删除值 `0`、`IdType.ASSIGN_ID`
- [ ] 新业务异常使用 `BizException`，全局异常处理器返回 `R.fail(code, msg)`
- [ ] 用户端 Controller 放在 `controller/app`，管理端放在 `controller/pc`
- [ ] 用户端接口路径以 `/app/v1` 开头
- [ ] 新业务实体使用 `BaseDO`、`@TableName("re_xxx")`，不直接改若依原有模块

### 3.3 认证和前端登录

- [ ] 后端存在 `POST /auth/v1/login`，返回 `R<Map>`，token 在 `data.token`
- [ ] 前端 `src/api/login.ts` 请求 `/auth/v1/login`
- [ ] 前端 `src/store/modules/user.ts` 从 `res.data.token` 读取 token
- [ ] `SecurityConfig` 放行 `/auth/v1/login`
- [ ] 前端构建 `pnpm build:prod` 通过

### 3.4 Flyway 和 x-file-storage

- [ ] `ruoyi-admin/pom.xml` 引入 `spring-boot-starter-flyway` 和 `flyway-mysql`
- [ ] `application.yml` 配置 `spring.flyway.enabled: true`、`locations: classpath:db/migration`、`baseline-on-migrate: true`
- [ ] `backend/ruoyi-admin/src/main/resources/db/migration/` 下存在迁移脚本
- [ ] 启动后数据库存在 `flyway_schema_history` 表
- [ ] `ruoyi-business/pom.xml` 引入 `x-file-storage-spring`
- [ ] `RuoYiApplication` 有 `@EnableFileStorage`
- [ ] `application.yml` 有 `dromara.x-file-storage` 本地存储配置
- [ ] 启动日志出现 `加载本地升级版存储平台：local-plus-1`

## 4. 构建检验

```powershell
# 后端
cd "D:\实训项目\project17\backend"
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests

# 前端
cd "D:\实训项目\project17\frontend"
pnpm build:prod

# AI
cd "D:\实训项目\project17\ai"
.\.venv\Scripts\python.exe -m pytest -q
```

预期：

- 后端输出 `BUILD SUCCESS`
- 前端输出构建完成、生成 `dist/`
- AI 输出 `1 passed`

## 5. 环境启动检验

### 5.1 MySQL

```powershell
Get-Service MySQL80
```

预期：`Running`。

数据库检查：

```powershell
mysql -uroot -p -e "SHOW DATABASES;"
```

预期：存在 `ry-vue`。

### 5.2 Redis

```powershell
redis-cli ping
```

预期：`PONG`。

### 5.3 启动后端

```powershell
cd "D:\实训项目\project17\backend"
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

预期：日志出现 `Started RuoYiApplication`，端口 8080 监听。

### 5.4 接口检验

```powershell
curl.exe http://localhost:8080/app/v1/health
curl.exe http://127.0.0.1:80/dev-api/app/v1/health
curl.exe http://localhost:8000/health
```

预期：

```json
{"code":200,"data":"ruoyi-business ok","msg":"操作成功"}
{"code":200,"data":"ruoyi-business ok","msg":"操作成功"}
{"status":"ok","service":"recycle-ai"}
```

### 5.5 登录接口检验

```powershell
curl.exe -X POST http://localhost:8080/auth/v1/login -H "Content-Type: application/json" -d "{}"
```

预期：不是 404，返回业务错误 JSON（例如验证码已失效/参数错误），说明统一认证入口已生效。

### 5.6 前端开发服务器

```powershell
cd "D:\实训项目\project17\frontend"
pnpm dev
```

预期：访问 `http://127.0.0.1:80/` 返回 200。

### 5.7 Flyway 运行检验

```powershell
mysql -uroot -p -D ry-vue -e "SHOW TABLES LIKE 'flyway%'; SELECT installed_rank,version,description,type,success FROM flyway_schema_history;"
```

预期：存在 `flyway_schema_history`，已有 `BASELINE` 记录且 `success = 1`；后续新增迁移脚本后出现对应版本记录。

## 6. Git 规范检验

```powershell
cd "D:\实训项目\project17"
git status --short
git branch -vv
git log --oneline -5
git ls-remote --heads origin
```

检查：

- [ ] 工作区干净，没有未提交的临时文件
- [ ] 远程存在 `master`、`develop`
- [ ] 功能开发从 `develop` 拉 `feature/*` 分支，修复用 `fix/*`
- [ ] 提交信息符合 `type(scope): 描述`
- [ ] 没有提交密钥、密码、真实数据、`node_modules`、`target`、`.venv`、`dist`
- [ ] PR 合并前按 `docs/pr-checklist.md` 检查
- [ ] GitHub Actions `Verify` 工作流运行通过，`backend`、`frontend`、`ai` 三个检查均为绿色

## 7. 项目经理本机实测记录（2026-12-30）

以下为本机实际执行结果：

| 检验项 | 结果 |
| :-- | :-- |
| 后端 Maven 构建 | 通过，9 个模块全部 `BUILD SUCCESS` |
| 前端 `pnpm build:prod` | 通过 |
| 前端开发服务器 | `http://127.0.0.1:80/` 返回 200 |
| 前端代理健康检查 | `http://127.0.0.1:80/dev-api/app/v1/health` 返回 `ruoyi-business ok` |
| AI `pytest` | 通过，`1 passed` |
| AI `/health` | 返回 `{"status":"ok","service":"recycle-ai"}` |
| Redis | `PONG` |
| MySQL | `MySQL80` 服务运行中，版本 8.0.42，`ry-vue` 存在 |
| 后端启动 | 通过，日志出现 `Started RuoYiApplication` |
| 后端 `/app/v1/health` | 返回 `{"code":200,"data":"ruoyi-business ok","msg":"操作成功"}` |
| 统一登录接口 | `/auth/v1/login` 已生效，空请求返回验证码已失效，不是 404 |
| Flyway | `flyway_schema_history` 已创建，存在 `BASELINE` 记录，`success=1` |
| x-file-storage | 启动日志显示加载 `local-plus-1` 本地存储平台；日志提示未实现 `FileRecorder`，文件上传之外的部分功能暂不可用 |

> 说明：当前 `V1__baseline.sql` 只用于建立 Flyway 基线，已有数据库首次启动会自动生成 `BASELINE` 记录；后续业务表从 `V2__...` 开始新增迁移脚本。
