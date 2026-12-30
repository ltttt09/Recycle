# 部署与环境规范（deploy.md）

> 适用对象：17组全体成员；维护人：运维/部署负责人（C），技术负责人（B）配合。  
> 当前项目处于本地环境搭建阶段，测试/预发/生产环境在具备服务器和域名后按本文件落地。

## 1. 环境划分

| 环境 | 用途 | 数据与模型 | 访问范围 | 当前状态 |
|---|---|---|---|---|
| 开发环境 | 本地开发与联调 | 脱敏样例数据，测试用模型服务 | 开发人员 | 已搭建（本机） |
| 测试环境 | 功能测试与集成测试 | 固定测试数据集，锁定模型版本 | 测试与开发 | 待搭建 |
| 预发环境 | 发布前验证与演示 | 接近生产的数据规模，与生产同配置 | 项目组与业务方 | 待搭建 |
| 生产/演示环境 | 正式对外服务/答辩演示 | 真实数据或验收演示数据，正式模型版本 | 运维与负责人 | 待搭建 |

禁止在测试环境直接连生产数据调试；禁止把真实用户数据、密钥写入仓库。

## 2. 本地环境与服务端口

| 服务 | 端口 | 启动方式 | 健康检查 |
|---|---|---|---|
| 管理端前端 | 80 | `pnpm dev`（开发）；生产由 Nginx 托管 `dist` | `GET http://127.0.0.1:80/` 返回 200 |
| 后端 | 8080 | `java -jar ruoyi-admin/target/ruoyi-admin.jar` | `GET http://localhost:8080/business/health` |
| AI 服务 | 8000 | `uvicorn app.main:app --host 127.0.0.1 --port 8000` | `GET http://localhost:8000/health` |
| MySQL | 3306 | Windows 服务 `MySQL80` | `mysqladmin ping` 或初始化脚本 |
| Redis | 6379 | `redis-server.exe redis.windows.conf` | `redis-cli ping` 返回 `PONG` |

本地启动完整步骤见 [README.md](README.md) 第 4 节；环境准备记录见 [docs/development-setup.md](docs/development-setup.md)。

## 3. 构建与运行

### 3.1 后端

```powershell
cd backend
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

- 构建产物：`backend/ruoyi-admin/target/ruoyi-admin.jar`。
- 生产运行建议使用 JDK 17+，通过环境变量或外部配置注入数据库密码和 `token.secret`，不把密钥写入 jar 或启动脚本。
- 启动前确认 MySQL、Redis 可用；首次部署执行数据库初始化/迁移脚本。
- 不在生产环境使用 `-DskipTests` 作为唯一验证，发布前必须完成测试和冒烟检查。

### 3.2 管理端前端

```powershell
cd frontend
pnpm install --frozen-lockfile
pnpm build:prod
```

- 构建产物：`frontend/dist/`。
- 开发环境 `pnpm dev`，Vite 代理 `/dev-api` 到 `http://localhost:8080`。
- 生产环境由 Nginx 托管 `dist`，将 `/prod-api/` 反向代理到后端 8080，并配置前端路由回退到 `index.html`；示例配置见 3.5。
- 前端环境变量只放公开配置，禁止放入任何密钥。

### 3.3 AI 服务

```powershell
cd ai
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt -r requirements-dev.txt
.\.venv\Scripts\python.exe -m pytest
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

- 当前 AI 服务仅提供 `/health`，模型服务地址、密钥、模型名、超时、重试、并发限制在模型选型后按 `agents.md` 配置。
- 生产环境建议使用进程守护（Windows 服务/NSSM 或容器）并限制外部访问，只允许后端调用；前端不直连 AI 服务。

### 3.4 小程序端

- 使用微信开发者工具导入 `miniprogram/`。
- 开发联调勾选“不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书”。
- 真机/发布需在微信公众平台配置合法 HTTPS 域名，并替换 `miniprogram/utils/config.js` 的 `BASE_URL`。
- 发布前完成体验版验证，保留版本号和审核记录。

### 3.5 Nginx 参考配置

以下为生产/预发参考，证书路径和域名按实际环境替换：

```nginx
server {
    listen 80;
    server_name example.com;

    root /opt/recycle/frontend/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /prod-api/ {
        proxy_pass http://127.0.0.1:8080/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 120s;
    }
}
```

## 4. 数据库初始化与迁移

- 本地初始化：`scripts/init-db.ps1` 读取 `MYSQL_ROOT_PASSWORD`，以 `--default-character-set=utf8mb4` 导入 `backend/sql/*.sql` 到 `ry-vue`。
- 生产/测试库按版本执行 SQL 迁移脚本，脚本必须可重复执行或带版本号只执行一次；菜单、字典、参数、定时任务脚本按 `rules.md` 的幂等要求编写。
- 执行前备份：`mysqldump --default-character-set=utf8mb4 --single-transaction -u root -p ry-vue > backup_YYYYMMDD_HHMM.sql`；备份文件不提交仓库。
- 禁止在业务代码中自动执行 DDL；禁止未经评审直接修改生产表结构。
- 初始化后校验中文数据、菜单权限、管理员账号和基础字典。

## 5. 配置与密钥管理

| 配置 | 注入方式 | 要求 |
|---|---|---|
| `MYSQL_ROOT_PASSWORD` | 环境变量/部署平台密文变量 | 不写入仓库、镜像、文档；本地用 `Read-Host` |
| `token.secret` | 外部配置/部署平台密文变量 | 仓库默认值仅用于本地；部署前替换为独立强密钥并定期轮换 |
| Redis 密码 | 外部配置/环境变量 | 如启用认证，按环境注入；不写入仓库 |
| 模型 API Key | 部署平台密文变量 | 只注入 AI 服务/后端，不进入前端 `VITE_*` |
| 前端 `VITE_*` | 构建环境变量 | 只放公开配置，不放密钥 |
| 数据库连接串 | 环境配置 | 按环境分离；不在代码中硬编码生产地址 |

- 仓库只保留带占位符的配置模板；`.env`、`.env.*`（除模板）不提交。
- 发布包内不包含真实密钥；日志不打印密钥、令牌、密码。
- 人员变动或疑似泄露时立即轮换密钥，并记录处理时间、影响范围。

## 6. 发布流程与版本

1. 功能分支通过 PR 合入 `main`，至少 1 名非作者评审通过。
2. 发布前在测试环境执行构建、单元/接口测试、权限与数据范围验证、冒烟检查。
3. 生成唯一版本号，格式 `主版本.次版本.构建号`（例如 `1.0.0`），与代码提交、配置快照、模型版本绑定，记录到发布台账。
4. 预发环境验证通过后，按灰度策略放量；观察错误率、时延、AI 调用失败率、内容安全拦截量。
5. 发布记录包含：版本号、提交号、构建时间、发布人、变更内容、回滚版本、验证结果。

当前项目尚未建立正式发布台账；首次预发/生产发布前创建 `docs/release-ledger.md` 并填写。

## 7. 回滚与故障处置

- 回滚以版本为单位，保留上一版本 jar、前端 `dist`、数据库备份和配置快照；目标 5 分钟内完成回滚。
- 数据库迁移必须向前兼容； destructive DDL 需单独评审并先备份。
- 模型/提示词变更回滚时同时回退提示词与模型版本，避免新提示词配旧模型。
- 故障分级：影响全量用户或数据安全立即回滚并上报；影响部分功能限时修复并降级；单点异常记录后例行处理。
- 每次故障输出简短记录：现象、定位过程、处理动作、后续改进，纳入 bad case/复盘清单。

## 8. 监控与健康检查

- 本地/测试：`tests/smoke/health-check.ps1` 检查后端、前端、AI 服务；后端日志检查 `ERROR|Exception|Cannot enhance`。
- 生产/预发至少监控：服务层（请求量、错误率、响应时延）、AI 层（调用成功率、超时率、token 消耗）、效果层（安全拦截量、无召回比例、异常输出样本）、资源层（CPU/内存/磁盘/Redis/MySQL 连接）。
- 阈值按试运行数据设定，不拍脑袋；告警通道和责任人明确。
- 关键接口健康检查：`/business/health`、`/health`、前端首页、登录接口。

## 9. 上线检查清单

| 检查项 | 通过标准 | 责任人 |
|---|---|---|
| 功能回归 | 核心场景全部通过，无阻断级缺陷 | C |
| 权限与数据范围 | 管理员/普通角色/无权限角色 401/403、菜单、按钮、数据范围通过 | B/C |
| 逻辑删除与审计 | 删除后列表/详情/关联/统计/导出不可见，审计字段完整 | B/C |
| 效果对比 | AI 评估指标不低于发布前基线（模型上线时） | B |
| 配置核对 | 生产配置与实际部署一致，密钥已注入，无默认密钥 | C |
| 容量评估 | 按预估峰值核对并发、数据库、Redis、模型配额 | C/B |
| 监控就绪 | 错误率、时延、调用量、AI 失败率告警已配置 | C |
| 回滚预案 | 回滚版本与步骤已确认并演练一次 | A/C |
| 文档同步 | README、deploy.md、agents.md、接口文档已更新 | A/B/C |
| 仓库状态 | PR 已评审、`main` 保护开启、无未提交密钥 | A |

## 10. GitHub 仓库设置清单

GitHub 仓库已创建：`https://github.com/ltttt09/Recycle.git`（默认分支 `main`），并已完成首次推送；请项目负责人完成以下设置：

1. 确认仓库 `Recycle` 默认分支为 `main`，按实训要求确认公开/私有。
2. 将本地 `main` 推送为远端 `main`；推送前确认 `git status` 干净、无密钥和忽略目录。
3. 开启 `main` 分支保护：禁止直接推送、禁止强推、禁止删除，合并请求至少 1 人评审通过。
4. 添加组员 A/B/C 为开发者；按 `docs/modules-and-branches.md` 配置模块负责人。
5. 开启 Pull Request 评审；涉及模块/分支变更的 PR 需 A 与对应模块负责人确认。
6. 可选：接入 GitHub Actions 或本地脚本执行后端构建、前端构建、AI 测试和冒烟检查。
7. 首次推送后记录远端地址、保护规则和评审记录到 `docs/modules-and-branches.md`。
