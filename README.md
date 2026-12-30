# 再生资源回收智能识别与行情计价

> 17组实训项目 · 基于 RuoYi-Vue / RuoYi-Vue3 的再生资源回收业务平台  
> 项目根目录：`D:\实训项目\project17` · GitHub：https://github.com/ltttt09/Recycle

## 1. 项目定位与业务目标

面向再生资源回收站点的称重、识别、复核和计价场景，提供“回收批次登记 → 图片/视频采集 → AI 识别 → 人工复核 → 行情计价 → 结果查询”的业务闭环。管理端用于基础数据、权限、批次、复核和行情管理，小程序端用于现场采集和结果查看，AI 服务负责识别与辅助判断。

项目当前处于环境搭建和规范建设阶段，尚未开始业务功能开发。所有开发以《基于若依框架二次开发的学习与说明》和本仓库规范为基线。

## 2. 工程结构

| 目录 | 说明 |
| :-- | :-- |
| `backend/` | RuoYi-Vue 3.9.3 后端多模块工程，新增业务模块 `ruoyi-business` |
| `frontend/` | RuoYi-Vue3 3.9.3 管理端（Vue 3 + Vite + Element Plus + TypeScript） |
| `miniprogram/` | 微信小程序原生端（现场采集、拍照上传、结果查看） |
| `ai/` | Python + FastAPI AI 服务（识别/计价辅助，后端代理调用） |
| `docs/` | 规范、设计、评审、报告和 ADR |
| `scripts/` | 本地初始化、构建辅助脚本 |
| `tests/` | 接口、端到端、冒烟测试 |
| `deploy/` | 部署模板与部署说明（当前仅 README，待补充） |

## 3. 后端模块规划

| 模块 | 说明 |
| :-- | :-- |
| `ruoyi-admin`（若依原有） | 后台管理系统 Web 入口，不植入新业务 |
| `ruoyi-common`（若依原有） | 公共工具、常量、实体基类、统一响应、缓存等 |
| `ruoyi-framework`（若依原有） | 安全、JWT、数据范围、Web 配置等框架能力 |
| `ruoyi-system`、`ruoyi-quartz`、`ruoyi-generator`（若依原有） | 系统管理、定时任务、代码生成；只维护不植入业务 |
| `ruoyi-business`（自建） | 新增业务唯一落点：Controller、Service、Mapper、DAO、Domain、VO、Config；已接入 MyBatis-Plus 3.5.19 与逻辑删除 |
| `ruoyi-ai`（如后续新建） | AI 相关独立模块，需先走模块评审；当前 AI 能力在 `ai/` 服务中，由后端代理调用 |

> 规则：新业务一律放在 `ruoyi-business`，不直接修改若依原有模块源码；根 `pom.xml` 的 `modules` 和 `ruoyi-admin/pom.xml` 的依赖只做最小追加。认证复用若依 `SysLoginService` / `TokenService` / JWT，不新建独立认证模块。

## 4. 固定版本

| 端 | 技术 | 固定版本 / 基线 |
| :-- | :-- | :-- |
| 后端 | RuoYi-Vue | 3.9.3，上游 commit `e7e155063cfd8d6993625835b5bd3910260cc981` |
| 后端 | Spring Boot / JDK | Spring Boot 4.1.2，JDK 17+ |
| 后端 | MyBatis-Plus | 3.5.19（`mybatis-plus-spring-boot4-starter`） |
| 后端 | MySQL / Redis | MySQL 8.0.42，Redis 3.2.100 |
| 管理端 | RuoYi-Vue3 | 3.9.3，typescript 分支，上游 commit `91d65691c9f0d9648f1a43088035cd411d19e7c4` |
| 管理端 | Vue / Element Plus / Vite / TypeScript | Vue 3.5.46，Element Plus 2.14.4，Vite 6.4.6，TypeScript 5.9.3 |
| 管理端 | 包管理 | pnpm 10.17.1 |
| 小程序端 | 微信小程序原生 | 微信开发者工具导入，基础库 3.7.12 |
| AI 服务 | Python / FastAPI / Uvicorn | Python 3.13.4，FastAPI 0.169.1，Uvicorn 0.58.0 |

版本不得擅自升级；确需升级时，先提交评审并同步更新本表、`docs/development-setup.md` 和部署说明。

## 5. 快速开始

以下命令在 Windows PowerShell 7+ 中执行，默认工作目录为项目根目录 `D:\实训项目\project17`。

### 5.1 环境准备

- JDK 17+（本机 `D:\jdk`）
- Maven 3.6.3（本机 `D:\apache-maven-3.6.3\apache-maven-3.6.3`）
- Node.js 22+、pnpm 10+
- Python 3.13+
- MySQL 8.0（服务名 `MySQL80`）
- Redis（本机 `C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100`）

### 5.2 启动 Redis

```powershell
cd "C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100"
.\redis-server.exe redis.windows.conf
```

验证：另开终端执行 `redis-cli ping`，返回 `PONG`。

### 5.3 初始化 MySQL

1. 启动 MySQL 服务（需要管理员权限）：
   ```powershell
   Start-Service MySQL80
   ```
2. 设置环境变量 `MYSQL_ROOT_PASSWORD`（不要写入仓库文件）：
   ```powershell
   $env:MYSQL_ROOT_PASSWORD = Read-Host "MySQL root 密码"
   ```
3. 执行初始化脚本：
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File ".\scripts\init-db.ps1"
   ```

脚本使用 `--default-character-set=utf8mb4` 导入 `backend/sql/*.sql`，目标库为 `ry-vue`。

### 5.4 启动后端

```powershell
cd "D:\实训项目\project17\backend"
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

验证：`GET http://localhost:8080/business/health` 返回 `{"msg":"ruoyi-business ok","code":200}`。

### 5.5 启动管理端

```powershell
cd "D:\实训项目\project17\frontend"
pnpm install
pnpm dev
```

默认开发端口 80，代理 `/dev-api` 到 `http://localhost:8080`。验证：`http://127.0.0.1:80/` 返回 200，`GET http://127.0.0.1:80/dev-api/business/health` 返回业务健康检查结果。

### 5.6 启动 AI 服务

```powershell
cd "D:\实训项目\project17\ai"
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt -r requirements-dev.txt
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

验证：`GET http://localhost:8000/health` 返回 `{"status":"ok","service":"recycle-ai"}`。

### 5.7 启动小程序端

1. 使用微信开发者工具导入 `D:\实训项目\project17\miniprogram`。
2. 本地联调时勾选“不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书”。
3. 修改 `miniprogram/utils/config.js` 的 `BASE_URL` 为后端地址；真机调试需使用局域网地址或已备案 HTTPS 域名。

### 5.8 冒烟检查

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File ".\tests\smoke\health-check.ps1"
```

脚本检查后端、前端、AI 服务健康状态，全部通过输出 `all checks passed`。

> 当前未配置 Docker Compose / 一键部署脚本；如后续引入容器化，按 `deploy.md` 补充，不把模板命令当成现有能力。

## 6. 环境变量与配置项

| 名称 | 位置 | 作用 | 必填 | 默认值 / 说明 |
| :-- | :-- | :-- | :-- | :-- |
| `MYSQL_ROOT_PASSWORD` | 后端运行环境 | `application-druid.yml` 读取的数据库密码 | 是 | 不写入仓库；本地用 `Read-Host` 临时设置 |
| `JAVA_HOME` | 后端构建环境 | 指定 JDK 17+ | 是 | 本机 `D:\jdk` |
| `VITE_APP_TITLE` | `frontend/.env.*` | 页面标题 | 是 | 各环境保持一致 |
| `VITE_APP_ENV` | `frontend/.env.*` | 环境标识 | 是 | development / staging / production |
| `VITE_APP_BASE_API` | `frontend/.env.*` | 前端请求前缀 | 是 | `/dev-api`、`/stage-api`、`/prod-api` |
| `VITE_BUILD_COMPRESS` | `frontend/.env.production` | 构建压缩 | 否 | `gzip` |
| `token.secret` | 后端配置 | JWT 签名密钥 | 是 | 仓库中为上游默认值，部署前必须替换为独立强密钥，不写入文档 |
| `server.port` | 后端配置 | 后端端口 | 否 | 8080 |
| `spring.data.redis.port` | 后端配置 | Redis 端口 | 否 | 6379 |
| `BASE_URL` | `miniprogram/utils/config.js` | 小程序后端地址 | 是 | 本地 `http://localhost:8080`；真机需局域网/HTTPS |

AI 服务当前仅提供健康检查；模型服务地址、密钥、模型名、温度、超时等参数在模型选型后按 `agents.md` 和 `deploy.md` 登记，不得写死在代码中。

## 7. 验收目标

- **功能范围**：回收批次登记、图片/视频采集、AI 识别、人工复核、行情计价、结果查询；管理端与小程序端主链路可演示。
- **权限与安全**：管理员、普通业务角色、无权限角色三类账号的 401/403、菜单权限、按钮权限、数据范围、逻辑删除和审计字段验证通过。
- **AI 效果**：先以 8 个示范细类的最小数据集完成可演示原型；识别准确率、召回率、响应时延等指标在模型评估后写入 `agents.md`，不以未评测数字作承诺。
- **工程验收**：后端打包启动、前端 `pnpm build:prod`、AI `pytest`、冒烟脚本全部通过；GitHub 仓库评审、分支保护和提交记录可追溯。
- **演示场景**：管理端创建批次 → 小程序拍照上传 → AI 返回识别结果 → 管理端人工复核 → 行情计价 → 查询结果。

## 8. 文档导航

| 文档 | 内容 |
| :-- | :-- |
| `rules.md` | 开发规范（模块、实体与表、数据权限、命名、接口、错误码、安全、事务、测试、协作等，唯一强制规范） |
| `deploy.md` | 部署文档（环境、本地/生产、配置密钥、发布回滚、常见问题） |
| `agents.md` | AI 资产台账（Agent、提示词、模型参数、检索、评估与 bad case） |
| `docs/architecture.md` | 架构总览：模块依赖、请求链路、机制速查 |
| `docs/pr-checklist.md` | PR Review 检查清单 |
| `docs/adr/` | 架构决策记录（主键、文件存储、缓存一致性） |
| `docs/backend-development.md` | 后端开发规范（模块、实体、接口、权限、逻辑删除） |
| `docs/frontend-development.md` | 管理端与小程序开发规范 |
| `docs/theme-and-i18n.md` | 全端主题与多语言设计规范 |
| `docs/modules-and-branches.md` | 项目模块、GitHub 分支方案与评审记录 |
| `docs/development-setup.md` | 本机环境准备与验收记录 |
| `docs/若依二次开发学习笔记.md` | 若依二次开发学习笔记 |

## 9. 当前状态

- [x] 后端 RuoYi-Vue 3.9.3、管理端 RuoYi-Vue3 3.9.3、小程序原生骨架、AI FastAPI 骨架已初始化。
- [x] `ruoyi-business` 模块、MyBatis-Plus 3.5.19、逻辑删除、健康检查已接入并验证。
- [x] MySQL、Redis、后端 8080、前端 80、AI 8000 本地联调通过。
- [x] 项目根目录已按经理要求统一为 `D:\实训项目\project17`，前后端、小程序、AI、文档、脚本、测试全部在根目录下。
- [x] GitHub 仓库 `https://github.com/ltttt09/Recycle` 已创建，`main` 与 `docs/project-norms` 分支已推送。
- [x] 已复制经理提供的 `documents` 规则模板，并按本项目实际完成规则文档适配（README、rules、deploy、architecture、pr-checklist、ADR）。
- [ ] 模块与分支方案评审通过并合并到 `main`。
- [ ] 首个业务功能开发（按需求分析报告和接口设计推进）。

## 10. 协作与评审

- 主分支 `main` 保持随时可发布，禁止直接推送；所有改动通过 GitHub Pull Request 合入。
- 功能分支从 `main` 拉出，命名 `feature/<模块>-<简述>`，生命周期不超过 3 天；修复用 `fix/<模块>-<简述>`，文档用 `docs/<主题>`。
- 合并请求至少 1 名非作者成员评审通过；涉及模块边界、权限、数据库、部署或公共接口的改动，需项目负责人和对应模块负责人共同确认。
- 提交信息使用 `type(scope): 描述`，type 取 `feat|fix|refactor|docs|test|chore`；禁止提交密钥、真实用户数据、`node_modules`、`target`、`.venv` 和本地日志。
- 分支保护与评审要求见 `docs/modules-and-branches.md` 和 `docs/pr-checklist.md`。
