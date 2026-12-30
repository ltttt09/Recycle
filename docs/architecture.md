# 架构总览（再生资源回收智能识别与行情计价）

## 1. 工程结构

```mermaid
graph TD
    subgraph backend
        ADMIN[ruoyi-admin<br/>Web入口] --> AUTH[ruoyi-auth<br/>统一认证]
        ADMIN --> BIZ[ruoyi-business]
        ADMIN --> FW[ruoyi-framework<br/>框架核心]
        AUTH --> FW
        BIZ --> FW
        FW --> SYS[ruoyi-system<br/>若依系统]
        FW --> COMMON[ruoyi-common<br/>公共工具]
        SYS --> COMMON
        QUARTZ[ruoyi-quartz<br/>定时任务集群] --> COMMON
    end
    subgraph 前端
        VUE[frontend/]
    end
    VUE --> ADMIN
```

模块依赖方向：`ruoyi-* 业务模块 → framework → system → common`，禁止反向依赖（rules.md 第 1 章）。

## 2. 请求链路（以一次业务查询为例）

```mermaid
sequenceDiagram
    participant C as 客户端
    participant F as TraceIdFilter
    participant J as JwtAuthenticationTokenFilter
    participant T as TenantContextHolder
    participant X as Controller(app/pc分包)
    participant S as Service
    participant M as Mapper(XML)
    participant I1 as DataFillInterceptor
    participant I2 as DataRuleInterceptor
    participant D as MySQL

    C->>F: 请求(带Authorization)
    F->>F: MDC注入traceId
    F->>J: 转发
    J->>J: 校验token -> LoginUser
    J->>T: 写入tenantId(来自登录时的绑定关系)
    J->>X: 转发
    X->>S: 调用
    S->>M: 调用
    M->>I1: Executor.update
    I1->>I1: 公共字段自动填充(雪花id/creator等)
    M->>I2: StatementHandler.prepare
    I2->>I2: SQL改写(逻辑删除deleted/租户tenant_id)
    I2->>D: 执行
    D-->>C: R<T>响应(带X-Trace-Id)
    J->>T: finally clear
```

## 3. 关键机制速查

| 机制 | 实现位置 | 说明 |
| :-- | :-- | :-- |
| 统一认证 | `ruoyi-auth` | 密码/验证码/第三方登录，会员复用 sys_user 体系 |
| 租户隔离 | `DataRuleInterceptor` + `TenantDO` | 继承 TenantDO 自动追加 `tenant_id`；绑定表 `re_tenant_user` |
| 逻辑删除 | `DataRuleInterceptor` | DELETE 改写为 UPDATE deleted=1；查询自动追加 deleted=0 |
| 公共字段填充 | `DataFillInterceptor` | id 雪花；creator/create_time/updater/update_time/deleted |
| 字段级权限/脱敏 | `@DataScope` / `@Sensitive` | 数据权限范围 / 出参打码（管理员不脱敏） |
| 幂等防重 | `@RepeatSubmit` / `RedisLock` | 接口防抖 / 分布式互斥 |
| 异步租户传递 | `TenantTaskDecorator` | 线程池/定时任务自动快照传递租户上下文 |
| 库结构版本 | Flyway | `db/migration/Vx__xxx.sql`，启动自动迁移 |
| 对象存储 | 对象存储模块（如 x-file-storage） | 后台「存储配置」维护，保存即生效 |

## 4. 多端接口

| 端 | 前缀 | 鉴权 |
| :-- | :-- | :-- |
| 管理后台 | 若依原规则 | sys_user + @PreAuthorize |
| 用户端 | `/app/v1/**` | 统一认证 token |
| 其他业务端 | `/merchant/v1/**` 等 | 统一认证 token（绑定租户） |
