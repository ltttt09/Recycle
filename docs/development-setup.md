# 开发前准备记录

> 2026-12-30 仓库统一说明：工作区已初始化为 GitHub monorepo 本地基线（`main` 初始提交 `93ea598`），规范稿在 `docs/project-norms` 分支，GitHub 仓库已创建（`https://github.com/ltttt09/Recycle.git`），`main` 与 `docs/project-norms` 分支已推送；《项目模块与 GitHub 分支方案》待评审。原 `backend/.git`、`frontend/.git` 独立克隆元数据已备份到工作区外（`C:\Users\suann\.capy\work\git-backup`），上游版本以上表 commit 记录为准；后续统一在根仓库按 `docs/modules-and-branches.md` 的分支策略开发。

## 1. 工作区

- 根目录：`D:\实训项目\project17`
- 基线文档：`docs/9.基于若依框架二次开发的学习与说明.docx`
- 学习笔记：`docs/若依二次开发学习笔记.md`
- 后端：`backend/`（RuoYi-Vue 3.9.3）
- 管理端前端：`frontend/`（RuoYi-Vue3 3.9.3，typescript 分支）
- 小程序端：`miniprogram/`（微信小程序原生骨架）
- AI 服务：`ai/`（Python + FastAPI 骨架）
- 脚本：`scripts/`
- 部署模板：`deploy/`
- 测试与验收：`tests/`

## 2. 固定版本

| 项目 | 版本 / 提交 |
|---|---|
| 后端 RuoYi-Vue | 3.9.3，commit `e7e155063cfd8d6993625835b5bd3910260cc981` |
| 前端 RuoYi-Vue3 | 3.9.3，typescript 分支，commit `91d65691c9f0d9648f1a43088035cd411d19e7c4` |
| Spring Boot | 4.1.2 |
| MyBatis-Plus | 3.5.19（`mybatis-plus-spring-boot4-starter`） |
| JDK | 17+（本机 `D:\jdk` 为 24.0.2，pom 编译级别 17） |
| Maven | 3.6.3（`D:\apache-maven-3.6.3\apache-maven-3.6.3`） |
| Node | v23.9.0（PATH）；v22.20.0 可用 |
| pnpm | 10.17.1 |
| MySQL | 8.0.42（服务名 `MySQL80`） |
| Redis | 3.2.100（本机手动启动） |
| Python | 3.13.4 |
| FastAPI / Uvicorn | 0.169.1 / 0.58.0 |

## 3. 后端准备

- 已在父 `pom.xml` 的 `dependencyManagement` 和 `modules` 中加入 `ruoyi-business`。
- 已在 `ruoyi-admin/pom.xml` 中加入 `ruoyi-business` 依赖。
- 已创建 `backend/ruoyi-business` 模块：
  - `controller/`、`service/`、`service/impl/`、`mapper/`、`dao/`、`dao/impl/`、`domain/`、`domain/vo/`、`config/`
  - `src/main/resources/mapper/business/`
  - 健康检查接口：`GET /business/health`（`@Anonymous`，用于验证模块接入）
- 未修改 `ruoyi-admin`、`ruoyi-framework`、`ruoyi-system`、`ruoyi-common`、`ruoyi-quartz`、`ruoyi-generator` 的 Java 代码。
- 已接入 MyBatis-Plus 3.5.19：
  - `ruoyi-business/pom.xml` 增加 `mybatis-plus-spring-boot4-starter`。
  - `config/MybatisPlusConfig.java` 在模块内将 `sqlSessionFactory` 替换为 `MybatisSqlSessionFactoryBean`，复用若依的 `mybatis.*` 配置，并设置逻辑删除字段 `delFlag`、删除值 `1`、未删除值 `0`。
  - 业务实体使用 `@TableName(value = "表名", excludeProperty = { "searchValue", "params" })`，排除 `BaseEntity` 中不对应数据库列的框架字段。
  - 已用临时探针表验证：插入、查询自动追加 `WHERE del_flag='0'`、`deleteById` 转为 `UPDATE ... SET del_flag='1'`、删除后查询不可见；验证后已移除探针代码与表。
  - 已验证若依原有登录、`getInfo`、`getRouters`、用户列表分页（PageHelper）在 MyBatis-Plus 工厂下正常。

## 4. 前端准备

- 已安装依赖：`pnpm install`。
- 已创建 `recycle` 业务域目录：
  - `src/views/recycle/`
  - `src/api/recycle/`
  - `src/types/recycle.ts`
- 已补充 `sortablejs@1.14.0` 为直接依赖（`FileUpload` 直接引用，pnpm 严格依赖模式下需要显式声明）。
- `pnpm build:prod` 已通过。
- 已用无头 Chrome 验证：登录页可访问，`admin` 登录成功，后台菜单（系统管理、系统监控、系统工具等）与用户管理页面正常加载，用户列表显示 2 条数据。

## 5. 小程序端准备

- 已创建微信小程序原生骨架：`app.js`、`app.json`、`app.wxss`、`project.config.json`、`sitemap.json`、`pages/index/`、`utils/config.js`、`utils/request.js`。
- 未使用 RuoYi-App 或其他现成框架。
- 使用微信开发者工具导入 `D:\实训项目\project17\miniprogram`；本地联调时勾选“不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书”。
- 后端地址在 `miniprogram/utils/config.js` 中配置，默认 `http://localhost:8080`。

## 6. AI 服务准备

- 已创建 Python + FastAPI 骨架：`app/main.py`、`app/api/health.py`、`tests/test_health.py`。
- 已创建虚拟环境 `ai/.venv` 并安装 `requirements.txt`、`requirements-dev.txt` 依赖。
- `pytest` 通过；`GET http://localhost:8000/health` 返回 `{"status":"ok","service":"recycle-ai"}`。

## 7. 测试与冒烟检查

- `tests/api/`、`tests/e2e/`、`tests/smoke/` 已创建。
- 冒烟脚本：`tests/smoke/health-check.ps1`，检查后端、前端、AI 服务健康状态。

## 8. 启动步骤

### 8.1 Redis

```powershell
cd "C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100"
.\redis-server.exe redis.windows.conf
```

验证：`redis-cli ping` 返回 `PONG`。

### 8.2 MySQL

1. 启动 `MySQL80` 服务（需要管理员权限）：
   ```powershell
   Start-Service MySQL80
   ```
2. 设置环境变量 `MYSQL_ROOT_PASSWORD`（`application-druid.yml` 通过 `${MYSQL_ROOT_PASSWORD:password}` 读取，不要把真实密码写入文件）。
3. 创建数据库 `ry-vue` 并导入 SQL：
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File "D:\实训项目\project17\scripts\init-db.ps1"
   ```
   脚本使用 `--default-character-set=utf8mb4` 并以原始文件重定向导入 `backend/sql/ry_20261117.sql` 与 `backend/sql/quartz.sql`，避免中文数据乱码。

### 8.3 后端

```powershell
cd "D:\实训项目\project17\backend"
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

验证：`GET http://localhost:8080/business/health` 返回 `{"msg":"ruoyi-business ok","code":200}`。

### 8.4 前端

```powershell
cd "D:\实训项目\project17\frontend"
pnpm dev
```

默认开发端口 80，代理 `/dev-api` 到 `http://localhost:8080`。

验证：`http://127.0.0.1:80/` 返回 200；`GET http://127.0.0.1:80/dev-api/business/health` 返回 `ruoyi-business ok`；`GET http://127.0.0.1:80/dev-api/captchaImage` 返回验证码数据。

### 8.5 AI 服务

```powershell
cd "D:\实训项目\project17\ai"
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

验证：`GET http://localhost:8000/health` 返回 `{"status":"ok","service":"recycle-ai"}`。

### 8.6 冒烟检查

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File "D:\实训项目\project17\tests\smoke\health-check.ps1"
```

## 9. 准备状态

- [x] 启动 MySQL80 服务并初始化 `ry-vue` 数据库（UTF-8 中文数据校验通过）。
- [x] Redis 启动并验证 `PONG`。
- [x] 后端 `ruoyi-business` 模块接入、MyBatis-Plus 3.5.19 接入与逻辑删除验证。
- [x] 后端打包、启动、`/business/health` 验证。
- [x] 前端依赖安装、`pnpm build:prod`、开发服务器与 `/dev-api` 代理验证。
- [x] 浏览器登录、后台菜单与用户管理页面验证。
- [x] 小程序端原生骨架初始化。
- [x] AI 服务 FastAPI 骨架初始化、依赖安装、测试与健康检查。
- [x] `tests/` 目录与冒烟脚本初始化。

开发前准备已完成。正式开发阶段从业务表设计、`ruoyi-business` 业务模块、管理端 `recycle` 页面、小程序业务页面与 AI 识别/计价能力开始。

## 10. 验收记录（2026-12-28）

- 服务端口：80（前端）、3306（MySQL）、6379（Redis）、8000（AI）、8080（后端）均在监听。
- 冒烟脚本：`[PASS] backend`、`[PASS] frontend`、`[PASS] ai`，`all checks passed`。
- 健康检查：后端 `/business/health` 返回 `{"msg":"ruoyi-business ok","code":200}`；AI `/health` 返回 `{"status":"ok","service":"recycle-ai"}`；前端返回 HTTP 200。
- 若依接口（admin + 验证码登录）：`login` 返回 `HTTP 200 / code=200 / 操作成功`；`getInfo` 返回 `admin / 若依`；`getRouters` 返回 `System、Monitor、Tool、Http://ruoyi.vip`；`/system/user/list` 返回 `total=2`；`/tool/gen/db/list` 返回 `total=18`。
- 数据库：`sys_menu` 查到 `1 系统管理 / 100 用户管理 / 1001 用户新增`，共 85 条；`sys_user` 为 `admin 若依 / ry 若依`。
- 后端改动范围：`git diff --stat` 为 3 个文件 `+15/-1`（根 `pom.xml` 加模块、`ruoyi-admin/pom.xml` 加依赖、`application-druid.yml` 改环境变量读取）；新增 `ruoyi-business/`；未改若依现有模块 Java 代码。
- 打包与日志：`ruoyi-admin.jar` 内含 `ruoyi-business-3.9.3.jar`、`mybatis-plus-spring-boot4-starter-3.5.19.jar`、`MybatisPlusConfig.class`、`BusinessHealthController.class`；后端日志扫描 `ERROR|Exception|Cannot enhance` 无匹配。
- 前端：`pnpm build:prod` 退出码 0（2835 modules transformed）；`http://127.0.0.1:80/` 返回 200；改动为 `package.json` 新增 `sortablejs`，新增 `src/api/recycle/`、`src/types/recycle.ts`、`src/views/recycle/`。

复核命令：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File "D:\实训项目\project17\tests\smoke\health-check.ps1"
curl.exe http://localhost:8080/business/health
curl.exe http://localhost:8000/health
git -C "D:\实训项目\project17" status --short
git -C "D:\实训项目\project17" diff --stat
Get-Content "D:\实训项目\project17\backend\logs\backend-console.log" | Select-String -Pattern "ERROR|Exception|Cannot enhance"
```

页面复核：浏览器打开 `http://127.0.0.1:80/`，用 admin 账号登录，左侧应显示“系统管理、系统监控、系统工具、若依官网”，用户管理列表 2 条。
