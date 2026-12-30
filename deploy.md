# 部署文档（再生资源回收智能识别与行情计价）

## 1. 环境要求

| 依赖 | 版本 |
| :-- | :-- |
| JDK | 17+ |
| Maven | 3.9+ |
| MySQL | 8.0+ |
| Redis | 5.0+ |
| Node.js | 18+（前端构建） |
| Nginx | 1.18+ |
| Docker + Compose | 最新稳定版（容器部署） |

## 2. 数据库初始化（首次）

数据库初始化（首次）：导入 `backend/sql/` 下若依基线脚本（按项目实际文件名）；业务表由 Flyway 在应用启动时自动迁移（`classpath:db/migration/`，已配置自动基线化，已有库无感升级）。

```bash
# 创建数据库（utf8mb4，字符集严禁修改，见 rules.md 8.2）
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS ry-vue DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -uroot -p ry-vue < backend/sql/ry_xxxxxx.sql
mysql -uroot -p ry-vue < backend/sql/quartz.sql
# 启动后端后 Flyway 自动创建/升级业务表
```

## 3. 后端部署（backend）

环境矩阵：

| 环境 | 激活方式 | 数据源/Redis |
| :-- | :-- | :-- |
| 本地开发 | 默认 profile | `application-dev.yml`，默认值 + 环境变量覆盖 |
| 生产 | `--spring.profiles.active=<生产profile>` | 全部环境变量注入，禁止写死密码 |
| Docker | compose 自动激活 | 容器网络地址，环境变量注入 |

```bash
cd backend
mvn clean package -DskipTests
java -jar ruoyi-admin/target/ruoyi-admin.jar --spring.profiles.active=<生产profile>
```

生产环境变量：`MYSQL_HOST`/`MYSQL_PORT`/`MYSQL_DATABASE`/`MYSQL_USERNAME`/`MYSQL_PASSWORD`、`REDIS_HOST`/`REDIS_PORT`/`REDIS_PASSWORD` 等（按项目实际配置项补充）。

## 4. Docker 一键部署（推荐）

前置：安装 Docker 与 Docker Compose。根目录执行（或项目内对应脚本）：

```bash
docker compose up -d --build      # 构建并启动 mysql + redis + backend + frontend
docker compose down               # 停止（数据保留；-v 彻底清理）
```

- MySQL 8 容器**固定 utf8mb4** 启动参数，首次启动按序自动导入基线脚本
- 后端配置 `healthcheck`（`/actuator/health`）后再让前端依赖启动

## 5. 本地运行

前置：JDK 17+、Maven 3.9+、Node 18+、MySQL 8（导入 `sql/` 基线）、Redis 5+。

```bash
# 后端
cd backend && mvn install -DskipTests && mvn spring-boot:run -pl ruoyi-admin
# 前端
cd frontend && npm install && npm run dev
```

## 6. 传统部署（手工步骤）

后端 `mvn clean package` 后 `nohup java -jar ... &`；Nginx 反向代理 `/prod-api/`（或项目约定前缀）到 8080。

## 7. 管理后台前端部署（frontend）

```bash
cd frontend
npm install
npm run build:prod      # 产物在 dist/
```

将 `dist/` 上传至服务器，Nginx 指向该目录；接口地址在 `.env.production` 的 `VITE_APP_BASE_API` 中配置。前端上传组件默认走统一对象存储接口（如已接入对象存储模块），存储平台在后台「存储配置」中维护。

## 8. 发布与回滚

1. 发布：代码打 tag `vX.Y.Z` 并附 changelog；Docker 环境重新构建镜像滚动更新。
2. 回滚：重新部署上一 tag 镜像即可；**数据库变更必须兼容式（只增不改）**，Flyway 脚本不回滚，保证旧版本代码在新结构上可运行。
3. 发布后观察：`/actuator/health`、错误日志（traceId 串联）、核心接口耗时。

## 9. 公共资源与权限申请（团队登记）

| 资源 | 申请方式 |
| :-- | :-- |
| MySQL/Redis 测试实例 | 项目管理员登记分配 |
| 对象存储 bucket / 上传目录 | 后台「存储配置」由管理员维护 |
| 第三方平台账号（短信/小程序/支付等） | 提申请由管理员开通并授权 |
| Git 仓库权限 | 管理员添加成员 |
| 生产环境与数据访问 | 需审批，禁止私自连接 |

> 密钥只在申请渠道一对一传递；发现泄露立即轮换并上报。

## 10. 常见问题

- **Flyway 校验和错误**：有人修改了已发布的迁移脚本——回滚该文件改动，新增版本号脚本修正（rules.md 10.2），禁止 `flyway clean`。
- **端口占用**：后端 8080 / 前端 80，先 `lsof -i :<端口>` 排查。
- **多租户不生效**：确认登录账号已绑定租户（绑定表），无绑定即为平台级（跨租户）。
- **逻辑删除异常**：确认实体带 `@TableName` 且表有 `deleted` 列；表在排除名单内则不生效（按预期）。
