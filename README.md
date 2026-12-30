# 再生资源回收智能识别与行情计价

基于若依（RuoYi-Vue）的再生资源回收智能识别与行情计价系统。

## 工程结构

| 目录 | 说明 |
| :-- | :-- |
| `backend` | Java 后端（若依多模块工程），管理后台 + 开放接口 |
| `frontend` | 管理后台前端（Vue 3 + Vite + Element Plus） |
| `miniprogram` | 小程序端（原生 / 如无可删除本行） |
| `ai/` | AI 识别服务（Python + FastAPI） |

## 后端模块规划

| 模块 | 说明 |
| :-- | :-- |
| `ruoyi-admin`（若依原有） | 后台管理系统 Web 入口 |
| `ruoyi-common`（若依原有） | 公共工具，公共能力集中于此 |
| `ruoyi-framework` 等基础模块 | 若依基础模块（只维护、不植入业务） |
| `ruoyi-auth`（自建） | 统一认证模块：账户+密码（用户名/手机号/邮箱）、验证码/第三方登录，各端复用 |
| `ruoyi-xxx`（按业务建） | 新业务一律独立模块，controller 按端分 `app`/`pc` 包 |

> 规则：新业务一律新建 `ruoyi-*` 模块，不直接在若依原有模块中植入业务，详见 `rules.md`。当前已建立的业务模块为 `ruoyi-business`。

## 快速开始

```bash
# Docker 一键部署（MySQL+Redis+后端+前端，自动初始化 utf8mb4 数据库）
bin/docker-up.sh

# 本地运行（需自备 MySQL 8 + Redis，先导入 backend/sql/ 下基线脚本）
bin/local-up.sh

# 手动方式
cd backend && mvn clean package -DskipTests && java -jar ruoyi-admin/target/ruoyi-admin.jar
cd frontend && npm install && npm run dev
```

数据库初始化脚本位于 `backend/sql/`（若依基线）；业务表结构由 Flyway 在应用启动时自动迁移。

## 文档导航

| 文档 | 内容 |
| :-- | :-- |
| `rules.md` | 开发规范（模块拆分、实体基类、逻辑删除、多租户、命名、错误码、安全、性能、协作等，唯一强制规范） |
| `deploy.md` | 部署文档（环境、本地/Docker/生产、发布回滚、公共资源申请、常见问题） |
| `docs/architecture.md` | 架构总览：模块依赖图、请求链路图、机制速查 |
| `docs/pr-checklist.md` | PR Review 检查清单（可粘贴为 Git 平台 PR 模板） |
| `docs/adr/` | 架构决策记录（ADR）：技术选型的结论与理由 |
