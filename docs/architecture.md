# 架构总览（再生资源回收智能识别与行情计价）

> 基于经理提供的通用模板并结合本项目实际裁剪。当前项目以 RuoYi-Vue 3.9.3 为后端基线、RuoYi-Vue3 3.9.3 为管理端基线，新增业务集中在 `ruoyi-business`，AI 能力在独立 FastAPI 服务中。

## 1. 工程结构

```mermaid
graph TD
    subgraph backend[backend/]
        ADMIN[ruoyi-admin<br/>Web入口] --> FW[ruoyi-framework<br/>安全/JWT/数据范围/Web配置]
        ADMIN --> BIZ[ruoyi-business<br/>新增业务模块]
        ADMIN --> QUARTZ[ruoyi-quartz<br/>定时任务]
        ADMIN --> GEN[ruoyi-generator<br/>代码生成]
        BIZ --> FW
        FW --> SYS[ruoyi-system<br/>系统管理]
        FW --> COMMON[ruoyi-common<br/>公共工具/BaseEntity/AjaxResult]
        SYS --> COMMON
        QUARTZ --> COMMON
        GEN --> COMMON
    end
    subgraph frontend[frontend/]
        VUE[RuoYi-Vue3<br/>Vue3 + Element Plus + Vite]
    end
    subgraph miniprogram[miniprogram/]
        MP[微信小程序原生]
    end
    subgraph ai[ai/]
        AI[FastAPI AI 服务]
    end
    VUE -->|/dev-api 或 /prod-api| ADMIN
    MP -->|/business/**| ADMIN
    ADMIN -->|后端 HTTP 代理| AI
```

模块依赖方向：`ruoyi-business` → `ruoyi-framework` → `ruoyi-system` → `ruoyi-common`；`ruoyi-admin` 依赖 `ruoyi-framework`、`ruoyi-business`、`ruoyi-quartz`、`ruoyi-generator`；禁止反向依赖，禁止业务模块依赖 `ruoyi-admin`。若依原有模块不植入业务代码（规则见 `rules.md` 第 1 章）。

## 2. 请求链路（以一次业务查询为例）

```mermaid
sequenceDiagram
    participant C as 客户端(管理端/小程序)
    participant J as JwtAuthenticationTokenFilter
    participant R as Redis
    participant S as SecurityFilterChain
    participant X as Controller(ruoyi-business)
    participant V as Service
    participant M as Mapper(XML)
    participant P as MyBatis-Plus/MySQL

    C->>J: 请求(Authorization: Bearer token)
    J->>J: 解析 JWT 取 login_user_key
    J->>R: 查询 login_tokens:<uuid>
    R-->>J: LoginUser(含权限/过期时间)
    J->>J: verifyToken 续期(剩余≤20分钟)
    J->>S: 写入 SecurityContextHolder 后继续过滤链
    S->>S: authorizeHttpRequests 判断是否登录
    S->>X: 地址放行后进入方法代理
    X->>X: @PreAuthorize("@ss.hasPermi(...)") 校验权限
    X->>V: 调用 Service
    V->>V: @DataScope 拼 params.dataScope
    V->>M: 调用 Mapper
    M->>P: MyBatis-Plus 自动追加 del_flag='0'，执行 SQL
    P-->>X: AjaxResult / TableDataInfo
    X-->>C: JSON 响应(code/msg/data 或 rows/total)
```

关键点：

- 登录认证由 `SysLoginController` → `SysLoginService` → `AuthenticationManager` → `UserDetailsServiceImpl` 完成；登录成功后 `TokenService` 生成 UUID 写入 Redis，JWT 只携带 `login_user_key` 和用户名，没有 `exp`。
- 每次请求由 `JwtAuthenticationTokenFilter` 查 Redis 恢复 `LoginUser`；Redis 会话过期/被删即 401。
- 权限分两层：过滤链地址级（`authorizeHttpRequests`）+ 方法级（`@PreAuthorize` + `PermissionService` 的 `@ss`）；数据范围由 `DataScopeAspect` 在 Service 查询前拼 SQL 片段。
- 逻辑删除由 MyBatis-Plus `@TableLogic` + `MybatisPlusConfig` 全局配置处理；自定义 SQL/关联/导出需手写 `del_flag='0'`。
- 当前未启用多租户、未引入 Flyway、未引入 x-file-storage；相关决策见 `docs/adr/`。

## 3. 关键机制速查

| 机制 | 实现位置 | 说明 |
| :-- | :-- | :-- |
| 登录认证 | `SysLoginController` / `SysLoginService` / `AuthenticationManager` | 验证码、前置校验、BCrypt 密码、错误次数锁定 |
| JWT 与会话 | `TokenService` / `JwtAuthenticationTokenFilter` / Redis | JWT 只带 UUID+用户名；`LoginUser` 全量存 Redis，默认 30 分钟，剩余 ≤20 分钟自动续期 |
| 权限校验 | `SecurityConfig` / `PermissionService`（`@ss`） / `@PreAuthorize` | 地址级 + 方法级；管理员 `*:*:*` 放行 |
| 数据范围 | `DataScopeAspect` / `@DataScope` / `${params.dataScope}` | 全部/自定义/本部门/本部门及以下/仅本人；管理员跳过 |
| 逻辑删除 | `@TableLogic` / `MybatisPlusConfig` | `del_flag CHAR(1)`，`0` 未删除、`1` 已删除；通用方法自动过滤 |
| 审计字段 | `BaseEntity` / Controller/Service / Mapper XML | `create_by/create_time/update_by/update_time/remark`；`sysdate()` 或自动填充 |
| 分页 | PageHelper + `startPage()` / `TableDataInfo` | 列表分页，`pageSize` 上限 100 |
| 缓存 | `RedisCache` / 若依参数、字典缓存 | 读多写少；先写库后删缓存；key 带 TTL |
| 幂等防重 | `@RepeatSubmit` | 写接口防重复提交；跨实例互斥如需要基于 Redis 实现并评审 |
| AI 服务 | `ai/` FastAPI + 后端代理 | 前端不直连 AI；超时/重试/降级/审计 |
| 数据库初始化 | `scripts/init-db.ps1` / `backend/sql/` | `utf8mb4` 导入基线 SQL；业务 SQL 版本化 |
| 文件存储 | 若依本地上传（`ruoyi.profile` / `/profile/**`） | 当前不引入 x-file-storage；对象存储后续评审 |
| 接口文档 | springdoc / Swagger UI | 新业务 Controller/DTO/VO 加 `@Tag`、`@Operation`、`@Schema` |
| 主题与多语言 | `docs/theme-and-i18n.md` | 管理端 CSS 变量/暗黑模式；i18n 规划 `zh-CN` / `en-US` |

## 4. 多端接口

| 端 | 入口/前缀 | 鉴权 | 说明 |
| :-- | :-- | :-- | :-- |
| 管理后台 | 若依原有接口 + `/business/**` | JWT + `@PreAuthorize` | 管理端 `frontend/` 通过 `/dev-api` 或 `/prod-api` 代理 |
| 小程序端 | `/business/**`（规划） | JWT | 原生微信小程序；当前仅骨架，后续按业务接口对接 |
| AI 服务 | 内部 `http://127.0.0.1:8000` | 仅后端访问 | 当前 `/health`；业务接口由后端代理调用，不直接暴露给前端 |
| 其他端 | 如需拆分，评审后确定 `/app/v1/**` 等 | 统一 JWT | 当前未拆分；Controller 按端分包需先评审 |

## 5. 当前边界与待建设

- 业务功能尚未开始：`ruoyi-business` 目前只有健康检查和 MyBatis-Plus 配置，业务表/接口按需求分析报告和接口设计推进。
- AI 服务目前只有 `/health`；识别模型、提示词、评估集和调用链待建设，按 `agents.md` 登记。
- 多租户、Flyway、对象存储、Docker Compose、独立认证模块均未引入；如需要先新增 ADR 并评审，不直接照搬模板假设。
