# 部署文档（再生资源回收智能识别与行情计价）

> 基于经理提供的通用模板并结合本项目实际裁剪。当前项目处于本地环境搭建阶段，测试/预发/生产环境在具备服务器和域名后按本文件落地。  
> 维护人：C（前端/小程序/测试/部署）；B（后端/AI）配合。

## 1. 环境要求

| 依赖 | 本项目版本 / 要求 |
| :-- | :-- |
| JDK | 17+（本机 `D:\jdk` 为 24.0.2，pom 编译级别 17） |
| Maven | 3.6.3（本机 `D:\apache-maven-3.6.3\apache-maven-3.6.3`） |
| MySQL | 8.0.42（服务名 `MySQL80`） |
| Redis | 3.2.100（本机手动启动） |
| Node.js / pnpm | Node 22+，pnpm 10.17.1 |
| Python / FastAPI / Uvicorn | Python 3.13.4，FastAPI 0.169.1，Uvicorn 0.58.0 |
| Nginx | 1.18+（生产/预发前端托管与反向代理） |
| Docker + Compose | 当前未配置；如后续引入按第 4 节补充 |

## 2. 数据库初始化（首次）

当前项目未引入 Flyway。若依基线 SQL 位于 `backend/sql/`，本地由 `scripts/init-db.ps1` 以 `utf8mb4` 导入；业务表结构变更使用版本化 SQL 脚本（放 `backend/sql/`，命名和评审按 `rules.md` 10.2）。

```powershell
# 本地初始化（PowerShell）
$env:MYSQL_ROOT_PASSWORD = Read-Host "MySQL root 密码"
powershell -NoProfile -ExecutionPolicy Bypass -File ".\scripts\init-db.ps1"
```

等价手工命令（按实际文件名）：

```bash
mysql --default-character-set=utf8mb4 -uroot -p -e "CREATE DATABASE IF NOT EXISTS ry-vue DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql --default-character-set=utf8mb4 -uroot -p ry-vue < backend/sql/ry_20261117.sql
mysql --default-character-set=utf8mb4 -uroot -p ry-vue < backend/sql/quartz.sql
```

- 数据库字符集统一 `utf8mb4`、排序规则 `utf8mb4_general_ci`；脚本使用 `--default-character-set=utf8mb4`，禁止用默认字符集导入导致中文乱码。
- 执行前备份：`mysqldump --default-character-set=utf8mb4 --single-transaction -u root -p ry-vue > backup_YYYYMMDD_HHMM.sql`；备份文件不提交仓库。
- 业务表 SQL 脚本必须可重复执行或带版本判断；已执行脚本不得修改，修正需新增版本脚本；禁止在业务代码中自动执行 DDL。

## 3. 后端部署（`backend/`）

### 3.1 本地/测试启动

```powershell
cd "D:\实训项目\project17\backend"
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

验证：`GET http://localhost:8080/business/health` 返回 `{"msg":"ruoyi-business ok","code":200}`。

### 3.2 配置与环境变量

| 配置 | 说明 |
| :-- | :-- |
| `MYSQL_ROOT_PASSWORD` | `application-druid.yml` 通过 `${MYSQL_ROOT_PASSWORD:password}` 读取；必须通过环境变量注入，不写入仓库 |
| `token.secret` | JWT 签名密钥；仓库中为上游默认值，部署前必须替换为独立强密钥并定期轮换，不写入文档/镜像/日志 |
| `server.port` | 默认 8080 |
| `spring.data.redis.port` | 默认 6379；如启用 Redis 密码通过环境配置注入 |
| `spring.profiles.active` | 默认 `druid`；如后续新增生产 profile，按环境分离配置 |

- 当前只有 `application.yml` / `application-druid.yml` 基线，没有独立的 dev/prod profile 文件；生产部署前由部署负责人补充 profile 或外部配置，禁止把生产密码写入仓库。
- 生产运行建议使用 JDK 17+，通过部署平台密文变量注入数据库密码和 `token.secret`；不在启动脚本中写死密钥。
- 启动前确认 MySQL、Redis 可用；首次部署执行数据库初始化/迁移脚本。

## 4. Docker 一键部署（当前未配置）

当前仓库没有 `docker-compose.yml`、`bin/docker-up.sh` 或容器镜像脚本，模板中的 Docker 命令不能直接使用。后续如引入容器化，需补充：

- `docker-compose.yml`（MySQL 8 + Redis + 后端 + 前端 + AI 服务）
- MySQL 8 容器固定 `--character-set-server=utf8mb4 --collation-server=utf8mb4_general_ci`，首次启动按序导入基线 SQL
- 后端健康检查（`/business/health` 或 Actuator）通过后再启动前端
- 环境变量模板只放占位符，不提交真实密钥
- 容器化方案需评审并更新本文件

## 5. 本地运行

完整步骤见 [README.md](README.md) 第 5 节；环境准备记录见 [docs/development-setup.md](docs/development-setup.md)。

```powershell
# 后端
cd "D:\实训项目\project17\backend"
$env:JAVA_HOME = "D:\jdk"
& "D:\apache-maven-3.6.3\apache-maven-3.6.3\bin\mvn.cmd" -pl ruoyi-admin -am package -DskipTests
java -jar ruoyi-admin\target\ruoyi-admin.jar

# 前端
cd "D:\实训项目\project17\frontend"
pnpm install
pnpm dev

# AI 服务
cd "D:\实训项目\project17\ai"
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

## 6. 传统部署（手工步骤）

1. 后端打包：`mvn -pl ruoyi-admin -am package -DskipTests`，将 `ruoyi-admin/target/ruoyi-admin.jar` 上传服务器；用 systemd/Windows 服务/NSSM 守护，启动参数和密钥通过环境变量/外部配置注入。
2. 前端构建：`pnpm build:prod`，将 `frontend/dist/` 上传服务器，由 Nginx 托管。
3. Nginx 将 `/prod-api/` 反向代理到后端 8080，前端路由回退到 `index.html`；示例见 7.2。
4. AI 服务用进程守护运行在 8000，仅允许后端访问；前端不直连 AI 服务。
5. 小程序端不部署到服务器，使用微信开发者工具上传体验版/审核发布。

## 7. 管理端前端部署（`frontend/`）

### 7.1 构建

```powershell
cd "D:\实训项目\project17\frontend"
pnpm install --frozen-lockfile
pnpm build:prod
```

构建产物在 `frontend/dist/`；环境变量在 `.env.production` 中配置（`VITE_APP_TITLE`、`VITE_APP_ENV`、`VITE_APP_BASE_API=/prod-api`、`VITE_BUILD_COMPRESS`）。前端 `VITE_*` 只放公开配置，禁止放任何密钥。

### 7.2 Nginx 参考配置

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

- 证书、域名、上传目录按实际环境替换；生产开启 HTTPS。
- 前端上传文件当前由若依本地存储（`ruoyi.profile` 目录，`/profile/**` 访问），生产需确认目录权限和备份；对象存储待后续评审（见 `docs/adr/0002-x-file-storage.md`）。

## 8. 发布与回滚

1. 发布：代码打 tag `vX.Y.Z` 并附 changelog；记录版本号、提交号、构建时间、发布人、变更内容、回滚版本、验证结果到发布台账（首次预发/生产发布前创建 `docs/release-ledger.md`）。
2. 发布前：测试环境构建、单元/接口测试、权限与数据范围、逻辑删除、冒烟检查通过；预发验证通过后再灰度/全量。
3. 回滚：以版本为单位，保留上一版本 jar、前端 `dist`、数据库备份和配置快照；目标 5 分钟内完成；数据库变更只增不改（新列可空/带默认值），禁止直接删改旧列语义；当前无 Flyway，SQL 脚本按版本管理，回滚前先备份。
4. 发布后观察：`/business/health`、`/health`、错误率、核心接口耗时、AI 调用失败率、内容安全拦截量；异常即停止放量并回滚。
5. 模型/提示词变更回滚时同时回退提示词与模型版本，避免新提示词配旧模型。

## 9. 公共资源与权限申请（团队登记）

| 资源 | 申请方式 |
| :-- | :-- |
| GitHub 仓库权限 | 管理员添加成员；`main` 开启分支保护 |
| MySQL/Redis 测试实例 | 项目管理员登记分配；禁止私自连生产库 |
| 对象存储 bucket / 上传目录 | 当前使用本地 `ruoyi.profile`；对象存储后续评审后由管理员维护 |
| 第三方平台账号（微信小程序 AppID、短信、支付等） | 提申请由管理员开通并授权 |
| 模型服务 API Key / 配额 | 由 B 申请，部署平台密文变量注入；不写入仓库/文档 |
| 生产环境与数据访问 | 需审批，禁止私自连接 |

> 密钥只在申请渠道一对一传递；发现泄露立即轮换并上报。

## 10. 常见问题

- **数据库中文乱码**：导入未带 `--default-character-set=utf8mb4` 或库/表字符集不是 `utf8mb4`；按第 2 节重新初始化并校验中文数据。
- **后端启动失败**：检查 `MYSQL_ROOT_PASSWORD` 是否设置、MySQL/Redis 是否启动、8080 是否被占用；查看 `backend/logs/`。
- **前端接口 404/跨域**：开发环境检查 Vite 代理 `/dev-api`；生产检查 Nginx `/prod-api/` 反向代理和 `VITE_APP_BASE_API`。
- **端口占用**：后端 8080 / 前端 80 / AI 8000 / MySQL 3306 / Redis 6379；用 `netstat -ano` 或资源监视器排查。
- **逻辑删除异常**：确认实体继承 `BaseEntity`、`@TableName(excludeProperty=...)`、`delFlag` 有 `@TableLogic`，表有 `del_flag CHAR(1)`；自定义 SQL/关联/导出必须显式加 `del_flag='0'`。
- **数据范围不生效**：确认 Service 有 `@DataScope`、Mapper XML 使用 `${params.dataScope}`、当前用户不是管理员且角色状态正常；低权限账号验证。
- **登录后接口 401**：检查 Redis 中 `login_tokens:<uuid>` 是否过期/被删、`Authorization: Bearer` 是否携带、`token.secret` 是否变化；禁用/删除用户不会自动踢旧会话，需删 Redis 会话。
- **AI 服务不可用**：检查 `GET http://localhost:8000/health`、Python 虚拟环境和端口 8000；AI 调用由后端代理，前端不直连。
- **代码生成后删除异常**：生成器默认可能是物理删除，按 `rules.md` 10.1 改为逻辑删除并补 `del_flag` 过滤后再提交。
