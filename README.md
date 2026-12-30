# 再生资源回收智能识别与行情计价

> 17组实训项目 · 基于 RuoYi-Vue / RuoYi-Vue3 的再生资源回收业务平台

## 1. 项目定位与业务目标

面向再生资源回收站点的称重、识别、复核和计价场景，提供“回收批次登记 → 图片/视频采集 → AI 识别 → 人工复核 → 行情计价 → 结果查询”的业务闭环。管理端用于基础数据、权限、批次、复核和行情管理，小程序端用于现场采集和结果查看，AI 服务负责识别与辅助判断。

项目当前处于环境搭建和规范建设阶段，尚未开始业务功能开发。所有开发以《基于若依框架二次开发的学习与说明》和本仓库规范为基线。

## 2. 技术栈与固定版本

| 端 | 技术 | 固定版本 / 基线 |
|---|---|---|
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

## 3. 仓库与目录结构

项目采用 GitHub monorepo（单仓库多模块）管理。仓库名为 `Recycle`（https://github.com/ltttt09/Recycle），默认分支 `main`；本地 `main` 基线和 `docs/project-norms` 规范分支已推送到该仓库，规范分支待评审。模块与分支评审稿见 [docs/modules-and-branches.md](docs/modules-and-branches.md)。

```text
.
├─ README.md                    项目入口
├─ rules.md                     开发硬约束
├─ agents.md                    AI 资产台账
├─ deploy.md                    部署与环境规范
├─ docs/                        规范、设计、验收和报告
├─ backend/                     RuoYi-Vue 后端 + ruoyi-business 业务模块
├─ frontend/                    RuoYi-Vue3 管理端
├─ miniprogram/                 微信小程序原生端
├─ ai/                          Python + FastAPI AI 服务
├─ scripts/                     本地初始化、构建辅助脚本
├─ tests/                       接口、端到端与冒烟测试
└─ deploy/                      部署模板与环境变量示例（按需补充）
```

目录职责：

- `backend/ruoyi-business/`：新增业务代码唯一落点，Controller、Service、Mapper、DAO、Domain、VO 均放本模块；不修改 RuoYi 自带模块源码。
- `frontend/src/views/<业务域>/`、`src/api/<业务域>/`、`src/types/`：新增业务页面、接口和类型；不往 `views/system`、`api/system` 塞新业务。
- `miniprogram/pages/<业务域>/`：小程序业务页面；`utils/request.js` 统一请求。
- `ai/app/`：AI 服务接口、编排、提示词和评估资产；提示词与模型参数在 `agents.md` 登记。
- `docs/`：规范、设计、评审、测试和验收材料；`docs/reports/` 存放需求调研/分析报告。

上游版本记录：`backend/` 来自 RuoYi-Vue 3.9.3，`frontend/` 来自 RuoYi-Vue3 3.9.3（typescript 分支）。原独立克隆的 git 元数据已备份到工作区外，上游 commit 见 `docs/development-setup.md`。

## 4. 本地启动步骤

以下命令在 Windows PowerShell 7+ 中执行，默认工作目录为仓库根目录 `D:\实训项目`。

### 4.1 环境准备

- JDK 17+（本机 `D:\jdk`）
- Maven 3.6.3（本机 `D:\apache-maven-3.6.3\apache-maven-3.6.3`）
- Node.js 22+、pnpm 10+
- Python 3.13+
- MySQL 8.0（服务名 `MySQL80`）
- Redis（本机 `C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100`）

### 4.2 启动 Redis

```powershell
cd "C:\Users\suann\Desktop\Personage\Study\javaweb\Redis-x64-3.2.100"
.\redis-server.exe redis.windows.conf
```

验证：另开终端执行 `redis-cli ping`，返回 `PONG`。

### 4.3 初始化 MySQL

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

### 4.4 启动后端

```powershell
cd "D:\实训项目\backend"
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

验证：`GET http://localhost:8080/business/health` 返回 `{"msg":"ruoyi-business ok","code":200}`。

### 4.5 启动管理端

```powershell
cd "D:\实训项目\frontend"
pnpm install
pnpm dev
```

默认开发端口 80，代理 `/dev-api` 到 `http://localhost:8080`。验证：`http://127.0.0.1:80/` 返回 200，`GET http://127.0.0.1:80/dev-api/business/health` 返回业务健康检查结果。

### 4.6 启动 AI 服务

```powershell
cd "D:\实训项目\ai"
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt -r requirements-dev.txt
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

验证：`GET http://localhost:8000/health` 返回 `{"status":"ok","service":"recycle-ai"}`。

### 4.7 启动小程序端

1. 使用微信开发者工具导入 `D:\实训项目\miniprogram`。
2. 本地联调时勾选“不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书”。
3. 修改 `miniprogram/utils/config.js` 的 `BASE_URL` 为后端地址；真机调试需使用局域网地址或已备案 HTTPS 域名。

### 4.8 冒烟检查

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File ".\tests\smoke\health-check.ps1"
```

脚本检查后端、前端、AI 服务健康状态，全部通过输出 `all checks passed`。

## 5. 环境变量与配置项

| 名称 | 位置 | 作用 | 必填 | 默认值 / 说明 |
|---|---|---|---|---|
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

AI 服务当前仅提供健康检查，模型服务地址、密钥、模型名、温度、超时等参数在模型选型后按 `agents.md` 和 `deploy.md` 登记，不得写死在代码中。

## 6. 验收目标

- **功能范围**：回收批次登记、图片/视频采集、AI 识别、人工复核、行情计价、结果查询；管理端与小程序端主链路可演示。
- **权限与安全**：管理员、普通业务角色、无权限角色三类账号的 401/403、菜单权限、按钮权限、数据范围、逻辑删除和审计字段验证通过。
- **AI 效果**：先以 8 个示范细类的最小数据集完成可演示原型；识别准确率、召回率、响应时延等指标在模型评估后写入 `agents.md`，不以未评测数字作承诺。
- **工程验收**：后端打包启动、前端 `pnpm build:prod`、AI `pytest`、冒烟脚本全部通过；GitHub 仓库评审、分支保护和提交记录可追溯。
- **演示场景**：管理端创建批次 → 小程序拍照上传 → AI 返回识别结果 → 管理端人工复核 → 行情计价 → 查询结果。

## 7. 规范与文档索引

| 文档 | 内容 |
|---|---|
| [rules.md](rules.md) | 编码、Git 与评审、接口、配置、安全、提交门禁 |
| [agents.md](agents.md) | Agent、提示词、模型参数、检索、评估与 bad case 台账 |
| [deploy.md](deploy.md) | 环境划分、构建发布、配置密钥、回滚、上线检查 |
| [docs/modules-and-branches.md](docs/modules-and-branches.md) | 项目模块、GitHub 分支方案与评审记录 |
| [docs/backend-development.md](docs/backend-development.md) | 后端模块、实体、接口、权限、数据范围、逻辑删除规范 |
| [docs/frontend-development.md](docs/frontend-development.md) | 管理端与小程序目录、路由、权限、请求、组件规范 |
| [docs/theme-and-i18n.md](docs/theme-and-i18n.md) | 全端主题、颜色、字体、暗黑模式、多语言设计规范 |
| [docs/development-setup.md](docs/development-setup.md) | 本机环境准备与验收记录 |
| [docs/若依二次开发学习笔记.md](docs/若依二次开发学习笔记.md) | 若依二次开发学习笔记 |

## 8. 当前状态

- [x] 后端 RuoYi-Vue 3.9.3、管理端 RuoYi-Vue3 3.9.3、小程序原生骨架、AI FastAPI 骨架已初始化。
- [x] `ruoyi-business` 模块、MyBatis-Plus 3.5.19、逻辑删除、健康检查已接入并验证。
- [x] MySQL、Redis、后端 8080、前端 80、AI 8000 本地联调通过。
- [x] 工作区已初始化为 Git monorepo，`main` 为基线分支；GitHub 仓库 `https://github.com/ltttt09/Recycle` 已创建，`main` 与 `docs/project-norms` 分支已推送，规范稿待评审。
- [ ] 模块与分支方案评审通过并合并到 `main`。
- [ ] 首个业务功能开发（按需求分析报告和接口设计推进）。

## 9. 协作与评审

- 主分支 `main` 保持随时可发布，禁止直接推送；所有改动通过 GitHub Pull Request 合入。
- 功能分支从 `main` 拉出，命名 `feature/<模块>-<简述>`，生命周期不超过 3 天；修复用 `fix/<模块>-<简述>`，文档用 `docs/<主题>`。
- 合并请求至少 1 名非作者成员评审通过；涉及模块边界、权限、数据库、部署或公共接口的改动，需项目负责人和对应模块负责人共同确认。
- 提交信息使用 `feat|fix|refactor|docs|test|chore: 说明`；禁止提交密钥、真实用户数据、`node_modules`、`target`、`.venv` 和本地日志。
